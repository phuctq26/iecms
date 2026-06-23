/**
 * notifications.js
 * Handles AJAX polling for the notification badge and dropdown
 */

document.addEventListener('DOMContentLoaded', function() {
    const badge = document.getElementById('notificationBadge');
    const notifList = document.getElementById('notificationList');
    const markAllBtn = document.getElementById('markAllReadBtn');
    const dropdownToggle = document.getElementById('notificationDropdown');
    
    // Check if the badge element exists on the page
    if (!badge) return;

    // Time ago formatter function
    function timeAgo(dateString) {
        const date = new Date(dateString);
        const now = new Date();
        const seconds = Math.floor((now - date) / 1000);
        
        let interval = seconds / 31536000;
        if (interval > 1) return Math.floor(interval) + " năm trước";
        
        interval = seconds / 2592000;
        if (interval > 1) return Math.floor(interval) + " tháng trước";
        
        interval = seconds / 86400;
        if (interval > 1) return Math.floor(interval) + " ngày trước";
        
        interval = seconds / 3600;
        if (interval > 1) return Math.floor(interval) + " giờ trước";
        
        interval = seconds / 60;
        if (interval > 1) return Math.floor(interval) + " phút trước";
        
        return "Vừa xong";
    }

    // Function to get icon based on event type
    function getNotificationIcon(eventType) {
        switch(eventType) {
            case 'REPLENISHMENT_REQUEST':
            case 'SKU_LOW_STOCK':
                return { icon: 'bi-exclamation-triangle-fill', bg: 'bg-danger' };
            case 'PO_READY_TO_RECEIVE':
            case 'SO_READY_TO_PICK':
                return { icon: 'bi-box-seam-fill', bg: 'bg-success' };
            case 'PO_PENDING_APPROVAL':
            case 'SO_PENDING_APPROVAL':
                return { icon: 'bi-hourglass-split', bg: 'bg-warning' };
            default:
                return { icon: 'bi-bell-fill', bg: 'bg-primary' };
        }
    }

    // Fetch unread count
    function fetchUnreadCount() {
        fetch('/notifications/unread-count')
            .then(response => response.json())
            .then(data => {
                const count = data.count || 0;
                badge.innerText = count > 99 ? '99+' : count;
                badge.style.display = count > 0 ? 'inline-block' : 'none';
            })
            .catch(error => console.error('Error fetching unread count:', error));
    }

    // Fetch recent notifications
    function fetchRecentNotifications() {
        // Show loading
        if (notifList) {
            notifList.innerHTML = `
                <li class="text-center py-4 text-muted" style="font-size: 0.85rem; list-style: none;">
                    <div class="spinner-border spinner-border-sm text-primary" role="status">
                        <span class="visually-hidden">Loading...</span>
                    </div>
                </li>
            `;
        }

        fetch('/notifications/recent')
            .then(response => response.json())
            .then(data => {
                if (!notifList) return;
                
                notifList.innerHTML = '';
                
                if (!data || data.length === 0) {
                    notifList.innerHTML = `
                        <li class="text-center py-4 text-muted" style="font-size: 0.85rem; list-style: none;">
                            <i class="bi bi-bell-slash d-block mb-2" style="font-size: 1.5rem;"></i>
                            Không có thông báo mới
                        </li>
                    `;
                    return;
                }

                data.forEach(notif => {
                    const styling = getNotificationIcon(notif.eventType);
                    const li = document.createElement('li');
                    if (!notif.read) li.classList.add('unread');
                    
                    const link = notif.linkUrl || '#';
                    
                    li.innerHTML = `
                        <a class="notification-item" href="javascript:void(0)" onclick="handleNotificationClick(event, ${notif.id}, '${link}')">
                            <div class="notif-icon ${styling.bg}">
                                <i class="bi ${styling.icon}"></i>
                            </div>
                            <div class="notif-body">
                                <div class="notif-text fw-600">${notif.title}</div>
                                <div class="notif-text text-muted" style="font-size: 0.8rem">${notif.content}</div>
                                <div class="notif-time mt-1">${timeAgo(notif.createdAt)}</div>
                            </div>
                        </a>
                    `;
                    notifList.appendChild(li);
                });
            })
            .catch(error => {
                console.error('Error fetching recent notifications:', error);
                if (notifList) {
                    notifList.innerHTML = `
                        <li class="text-center py-4 text-danger" style="font-size: 0.85rem; list-style: none;">
                            Lỗi khi tải thông báo.
                        </li>
                    `;
                }
            });
    }

    // Handle clicking a notification
    window.handleNotificationClick = function(event, notifId, link) {
        event.preventDefault();
        
        // Extract CSRF Token from the logout form that exists in the header
        const csrfInput = document.querySelector('input[name="_csrf"]');
        
        let headers = {
            'Content-Type': 'application/json'
        };
        
        if (csrfInput) {
            headers['X-CSRF-TOKEN'] = csrfInput.value;
        }

        // Mark as read then navigate
        fetch('/notifications/mark-read/' + notifId, {
            method: 'POST',
            headers: headers
        }).then(() => {
            if (link && link !== '#' && link !== 'null') {
                window.location.href = link;
            } else {
                fetchUnreadCount();
                fetchRecentNotifications();
            }
        }).catch(err => {
            console.error('Error marking as read', err);
            // Still navigate even if mark read fails
            if (link && link !== '#' && link !== 'null') {
                window.location.href = link;
            }
        });
    };

    // When dropdown is opened, fetch the recent list
    if (dropdownToggle) {
        dropdownToggle.addEventListener('show.bs.dropdown', function () {
            fetchRecentNotifications();
        });
    }

    // Initial load of badge count
    fetchUnreadCount();

    // Poll every 30 seconds
    setInterval(fetchUnreadCount, 30000);

    // Initialize TomSelect for notification list page
    const actionTypesSelect = document.getElementById("actionTypes");
    if (actionTypesSelect) {
        new TomSelect("#actionTypes", {
            plugins: ['remove_button'],
            create: false,
            maxItems: null,
            placeholder: "Tất cả loại thông báo",
            allowEmptyOption: true
        });
    }
});
