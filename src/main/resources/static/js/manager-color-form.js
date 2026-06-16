// ══════════════════════════════════════════════════════
//  Palette phổ biến
// ══════════════════════════════════════════════════════
const PALETTE = [
    { hex: '#FFFFFF', name: 'Trắng' },
    { hex: '#F5F5F5', name: 'Trắng xám' },
    { hex: '#D1D5DB', name: 'Xám nhạt' },
    { hex: '#6B7280', name: 'Xám' },
    { hex: '#111827', name: 'Đen' },
    { hex: '#EF4444', name: 'Đỏ' },
    { hex: '#F97316', name: 'Cam' },
    { hex: '#EAB308', name: 'Vàng' },
    { hex: '#22C55E', name: 'Xanh lá' },
    { hex: '#06B6D4', name: 'Xanh ngọc' },
    { hex: '#3B82F6', name: 'Xanh dương' },
    { hex: '#6366F1', name: 'Tím lam' },
    { hex: '#8B5CF6', name: 'Tím' },
    { hex: '#EC4899', name: 'Hồng' },
    { hex: '#F43F5E', name: 'Đỏ hồng' },
    { hex: '#A16207', name: 'Nâu vàng' },
    { hex: '#92400E', name: 'Nâu đậm' },
    { hex: '#1D4ED8', name: 'Xanh navy' },
    { hex: '#065F46', name: 'Xanh rêu' },
    { hex: '#831843', name: 'Hồng đậm' },
];

// ══════════════════════════════════════════════════════
//  State
// ══════════════════════════════════════════════════════
let currentHex = '#3B82F6';
// Map: name (lowercase) → {name, hex} để tránh trùng
const addedColors = new Map();

// ══════════════════════════════════════════════════════
//  Render palette
// ══════════════════════════════════════════════════════
function renderPalette() {
    const grid = document.getElementById('paletteGrid');
    grid.innerHTML = '';
    PALETTE.forEach(p => {
        const div = document.createElement('div');
        div.className = 'palette-swatch';
        div.style.background = p.hex;
        div.title = p.name;
        div.onclick = () => selectPaletteColor(p.hex, p.name);
        // Thêm border trắng cho màu sáng
        if (isLight(p.hex)) div.style.borderColor = '#bbb';
        grid.appendChild(div);
    });
}

function selectPaletteColor(hex, name) {
    document.getElementById('colorWheel').value = hex;
    onColorChange(hex);
    document.getElementById('colorNameInput').value = name;
    document.getElementById('colorNameInput').focus();
}

// ══════════════════════════════════════════════════════
//  Color picker change
// ══════════════════════════════════════════════════════
function onColorChange(hex) {
    currentHex = hex;
    document.getElementById('swatchDot').style.background = hex;
    document.getElementById('hexDisplay').textContent = hex.toUpperCase();
    // Cập nhật tên nếu đang trống
    const nameInput = document.getElementById('colorNameInput');
    if (!nameInput.value.trim()) {
        const match = PALETTE.find(p => p.hex.toLowerCase() === hex.toLowerCase());
        if (match) nameInput.value = match.name;
    }
    // Text màu của swatch
    document.getElementById('previewSwatch').style.borderColor = isLight(hex) ? '#ccc' : 'transparent';
}

// Kiểm tra màu sáng hay tối
function isLight(hex) {
    const r = parseInt(hex.slice(1, 3), 16);
    const g = parseInt(hex.slice(3, 5), 16);
    const b = parseInt(hex.slice(5, 7), 16);
    return (r * 299 + g * 587 + b * 114) / 1000 > 155;
}

// ══════════════════════════════════════════════════════
//  Thêm màu
// ══════════════════════════════════════════════════════
function addColor() {
    const nameInput = document.getElementById('colorNameInput');
    const name = nameInput.value.trim();

    if (!name) { showError('Vui lòng nhập tên màu sắc.'); return; }
    if (name.length > 50) { showError('Tên màu không được vượt quá 50 ký tự.'); return; }
    if (addedColors.has(name.toLowerCase())) {
        showError(`Màu "${name}" đã được thêm rồi.`); return;
    }

    createColorTag(name, currentHex);
    addedColors.set(name.toLowerCase(), { name, hex: currentHex });

    nameInput.value = '';
    nameInput.focus();
    hideError();
    updateCount();
}

// ══════════════════════════════════════════════════════
//  Tạo tag DOM
// ══════════════════════════════════════════════════════
function createColorTag(name, hex) {
    const container = document.getElementById('colorTagContainer');
    document.getElementById('emptyHint').style.display = 'none';
    container.classList.add('has-items');

    const tag = document.createElement('span');
    tag.className = 'color-tag';
    tag.dataset.name = name.toLowerCase();

    const textColor = isLight(hex) ? '#333' : '#fff';
    tag.innerHTML = `
        <span class="dot" style="background:${hex};"></span>
        <span style="color:#333;">${escHtml(name)}</span>
        <span style="font-family:monospace;font-size:0.72rem;color:#999;">${hex.toUpperCase()}</span>
        <button class="remove-btn" onclick="removeColor(this,'${name.toLowerCase()}')" title="Xóa">
            <i class="bi bi-x"></i>
        </button>`;
    container.appendChild(tag);
}

// ══════════════════════════════════════════════════════
//  Xóa tag
// ══════════════════════════════════════════════════════
function removeColor(btn, key) {
    btn.closest('.color-tag').remove();
    addedColors.delete(key);
    updateCount();
    if (addedColors.size === 0) {
        document.getElementById('emptyHint').style.display = '';
        document.getElementById('colorTagContainer').classList.remove('has-items');
    }
}

// ══════════════════════════════════════════════════════
//  Clear all
// ══════════════════════════════════════════════════════
function clearAll() {
    addedColors.clear();
    const c = document.getElementById('colorTagContainer');
    c.innerHTML = '<span class="empty-hint" id="emptyHint">Chưa có màu nào được thêm</span>';
    c.classList.remove('has-items');
    document.getElementById('colorNameInput').value = '';
    hideError();
    updateCount();
}

// ══════════════════════════════════════════════════════
//  Submit
// ══════════════════════════════════════════════════════
function submitForm() {
    if (addedColors.size === 0) {
        showError('Bạn chưa thêm màu nào. Hãy thêm ít nhất 1 màu trước khi lưu.'); return;
    }

    const container = document.getElementById('hiddenInputsContainer');
    container.innerHTML = '';

    addedColors.forEach(({ name, hex }) => {
        // Gửi tên màu
        const n = document.createElement('input');
        n.type = 'hidden'; n.name = 'names'; n.value = name;
        container.appendChild(n);
    });

    document.getElementById('colorForm').submit();
}

// ══════════════════════════════════════════════════════
//  Helpers
// ══════════════════════════════════════════════════════
function showError(msg) {
    const el = document.getElementById('colorError');
    el.textContent = msg; el.style.display = 'block';
}
function hideError() {
    document.getElementById('colorError').style.display = 'none';
}
function updateCount() {
    document.getElementById('tagCount').textContent = `${addedColors.size} màu`;
}
function escHtml(s) {
    return s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

// ══════════════════════════════════════════════════════
//  Init
// ══════════════════════════════════════════════════════
document.addEventListener('DOMContentLoaded', () => {
    renderPalette();
    onColorChange('#3B82F6');
});
