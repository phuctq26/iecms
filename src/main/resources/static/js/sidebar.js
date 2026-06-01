/**
 * ============================================================
 * IECMS WMS — Sidebar Controller (sidebar.js)
 * 
 * Xử lý:
 *   1. Toggle thu gọn/mở rộng Sidebar (Desktop)
 *   2. Lưu trạng thái vào localStorage
 *   3. Responsive: Mobile overlay + Backdrop
 *   4. Tooltip khi Sidebar thu gọn
 *   5. Tự động highlight active menu dựa trên URL
 *   6. Đồng bộ aria-expanded cho submenu đang mở
 * ============================================================
 */

(function () {
    'use strict';

    document.addEventListener('DOMContentLoaded', function () {
        // ===================== DOM REFERENCES =====================
        const wrapper     = document.getElementById('appWrapper');
        const sidebar     = document.getElementById('sidebar');
        const toggleBtn   = document.getElementById('sidebarToggle');
        const backdrop    = document.getElementById('sidebarBackdrop');

        // Safe check: Only run if essential layout wrapper and sidebar exist
        if (!wrapper || !sidebar) return;

        const STORAGE_KEY     = 'iecms_sidebar_collapsed';
        const COLLAPSED_CLASS = 'sidebar-collapsed';
        const MOBILE_CLASS    = 'sidebar-mobile-open';
        const BREAKPOINT      = 992; // px

        // ===================== 1. SIDEBAR TOGGLE =====================

        /**
         * Desktop: Toggle class 'sidebar-collapsed' on wrapper
         * Mobile:  Toggle class 'sidebar-mobile-open' on wrapper
         */
        function toggleSidebar() {
            if (window.innerWidth >= BREAKPOINT) {
                // Desktop toggle
                wrapper.classList.toggle(COLLAPSED_CLASS);
                const isCollapsed = wrapper.classList.contains(COLLAPSED_CLASS);
                localStorage.setItem(STORAGE_KEY, isCollapsed ? '1' : '0');

                // Destroy any existing tooltips when expanding
                if (!isCollapsed) {
                    destroyAllTooltips();
                }
            } else {
                // Mobile toggle (overlay)
                wrapper.classList.toggle(MOBILE_CLASS);
            }
        }

        // Toggle button click
        if (toggleBtn) {
            toggleBtn.addEventListener('click', toggleSidebar);
        }

        // Backdrop click → close mobile sidebar
        if (backdrop) {
            backdrop.addEventListener('click', function () {
                wrapper.classList.remove(MOBILE_CLASS);
            });
        }

        // ===================== 2. RESTORE STATE =====================
        function restoreState() {
            if (window.innerWidth >= BREAKPOINT) {
                const saved = localStorage.getItem(STORAGE_KEY);
                if (saved === '1') {
                    wrapper.classList.add(COLLAPSED_CLASS);
                }
            } else {
                // On mobile, always start collapsed (sidebar hidden)
                wrapper.classList.remove(COLLAPSED_CLASS);
            }
        }

        restoreState();

        // ===================== 3. RESPONSIVE HANDLER =====================
        let previousWidth = window.innerWidth;

        function onResize() {
            const currentWidth = window.innerWidth;

            // Crossing from mobile to desktop
            if (previousWidth < BREAKPOINT && currentWidth >= BREAKPOINT) {
                wrapper.classList.remove(MOBILE_CLASS);
                restoreState();
            }

            // Crossing from desktop to mobile
            if (previousWidth >= BREAKPOINT && currentWidth < BREAKPOINT) {
                wrapper.classList.remove(COLLAPSED_CLASS);
            }

            previousWidth = currentWidth;
        }

        // Debounce resize events for performance
        let resizeTimer;
        window.addEventListener('resize', function () {
            clearTimeout(resizeTimer);
            resizeTimer = setTimeout(onResize, 100);
        });

        // ===================== 4. TOOLTIP (Collapsed Mode) =====================
        let tooltipEl = null;

        function createTooltip() {
            if (tooltipEl) return tooltipEl;
            tooltipEl = document.createElement('div');
            tooltipEl.className = 'sidebar-tooltip';
            tooltipEl.setAttribute('role', 'tooltip');
            document.body.appendChild(tooltipEl);
            return tooltipEl;
        }

        function showTooltip(target) {
            // Only show tooltips in collapsed mode on desktop
            if (!wrapper.classList.contains(COLLAPSED_CLASS)) return;
            if (window.innerWidth < BREAKPOINT) return;

            const navLink = target.closest('.nav-link');
            if (!navLink) return;

            // Don't show for submenu items
            if (navLink.closest('.sidebar-submenu')) return;

            const textEl = navLink.querySelector('.nav-text');
            if (!textEl) return;

            const tip = createTooltip();
            tip.textContent = textEl.textContent.trim();

            // Position tooltip vertically centered to the nav-link
            const rect = navLink.getBoundingClientRect();
            tip.style.top = (rect.top + rect.height / 2 - 14) + 'px';

            // Show with animation
            requestAnimationFrame(function () {
                tip.classList.add('show');
            });
        }

        function hideTooltip() {
            if (tooltipEl) {
                tooltipEl.classList.remove('show');
            }
        }

        function destroyAllTooltips() {
            hideTooltip();
        }

        // Attach hover events to sidebar nav links
        if (sidebar) {
            sidebar.addEventListener('mouseover', function (e) {
                showTooltip(e.target);
            });
            sidebar.addEventListener('mouseout', function (e) {
                hideTooltip();
            });
        }

        // ===================== 5. AUTO-HIGHLIGHT ACTIVE MENU =====================
        /**
         * Fallback: If the server doesn't set `activeMenu`/`activeSubMenu`,
         * JavaScript matches the current URL path against sidebar links
         * and adds the 'active' class + expands the parent submenu.
         */
        function highlightActiveMenu() {
            if (!sidebar) return;

            const currentPath = window.location.pathname;
            const allLinks    = sidebar.querySelectorAll('.sidebar-nav .nav-link[href]');
            let bestMatch     = null;
            let bestLength    = 0;

            // Find the most specific matching link (longest prefix match)
            allLinks.forEach(function (link) {
                const href = link.getAttribute('href');
                if (!href || href === '#') return;

                // Skip collapse toggle links
                if (link.hasAttribute('data-bs-toggle')) return;

                if (currentPath === href || currentPath.startsWith(href + '/')) {
                    if (href.length > bestLength) {
                        bestLength = href.length;
                        bestMatch  = link;
                    }
                }
            });

            if (bestMatch) {
                // Skip if server already set an active class
                if (sidebar.querySelector('.nav-link.active')) return;

                // Set active on the matched link
                bestMatch.classList.add('active');

                // If it's inside a submenu, expand the parent collapse
                const parentCollapse = bestMatch.closest('.sidebar-submenu');
                if (parentCollapse) {
                    parentCollapse.classList.add('show');

                    // Also activate the parent toggle link and set aria-expanded
                    const toggleLink = sidebar.querySelector(
                        '[href="#' + parentCollapse.id + '"]'
                    );
                    if (toggleLink) {
                        toggleLink.classList.add('active');
                        toggleLink.setAttribute('aria-expanded', 'true');
                    }
                }
            }
        }

        highlightActiveMenu();

        // ===================== 6. SUBMENU CHEVRON SYNC =====================
        /**
         * Bootstrap fires show.bs.collapse / hide.bs.collapse events.
         * We listen to sync the aria-expanded on the toggle link
         * (CSS handles the chevron rotation via [aria-expanded="true"]).
         */
        if (sidebar) {
            sidebar.addEventListener('show.bs.collapse', function (e) {
                const toggle = sidebar.querySelector('[href="#' + e.target.id + '"]');
                if (toggle) toggle.setAttribute('aria-expanded', 'true');
            });

            sidebar.addEventListener('hide.bs.collapse', function (e) {
                const toggle = sidebar.querySelector('[href="#' + e.target.id + '"]');
                if (toggle) toggle.setAttribute('aria-expanded', 'false');
            });
        }

        // ===================== 7. CLOSE MOBILE ON LINK CLICK =====================
        /**
         * On mobile, clicking a non-toggle nav link should close the sidebar overlay.
         */
        if (sidebar) {
            sidebar.addEventListener('click', function (e) {
                if (window.innerWidth >= BREAKPOINT) return;

                const link = e.target.closest('.nav-link');
                if (!link) return;

                // Don't close if it's a submenu toggle
                if (link.hasAttribute('data-bs-toggle')) return;

                // Close mobile sidebar after a short delay (for visual feedback)
                setTimeout(function () {
                    wrapper.classList.remove(MOBILE_CLASS);
                }, 150);
            });
        }

        // ===================== 8. MARK ALL NOTIFICATIONS READ =====================
        const markAllBtn = document.getElementById('markAllReadBtn');
        if (markAllBtn) {
            markAllBtn.addEventListener('click', function () {
                // Visual feedback: remove unread styling
                const unreadItems = document.querySelectorAll('.notification-item.unread');
                unreadItems.forEach(function (item) {
                    item.classList.remove('unread');
                });

                // Hide the badge
                const badge = document.querySelector('.notification-badge');
                if (badge) {
                    badge.style.display = 'none';
                }

                // Hide the "mark all" button itself
                markAllBtn.style.display = 'none';

                // Send AJAX request to server to persist
                fetch('/api/notifications/mark-all-read', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json',
                        // Include CSRF token if using Spring Security
                        'X-CSRF-TOKEN': getCSRFToken()
                    }
                }).catch(function (err) {
                    console.warn('Failed to mark notifications as read:', err);
                });
            });
        }

        /**
         * Helper: Get CSRF token from meta tag (Spring Security convention)
         * Add to base.html head: <meta name="_csrf" th:content="${_csrf.token}" />
         */
        function getCSRFToken() {
            const meta = document.querySelector('meta[name="_csrf"]');
            return meta ? meta.getAttribute('content') : '';
        }
    });
})();
