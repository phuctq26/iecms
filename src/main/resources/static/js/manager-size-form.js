// ══════════════════════════════════════════════════════
//  State
// ══════════════════════════════════════════════════════
let currentType = 'LETTER';           // 'LETTER' | 'NUMBER'
const addedSizes = new Set();         // tránh trùng trong session

// ══════════════════════════════════════════════════════
//  Chọn loại size
// ══════════════════════════════════════════════════════
function selectType(type) {
    currentType = type;
    document.getElementById('selectedType').value = type;
    document.getElementById('formType').value = type;

    document.getElementById('btnLetter').classList.toggle('active', type === 'LETTER');
    document.getElementById('btnNumber').classList.toggle('active', type === 'NUMBER');
    document.getElementById('letterPresetsBox').style.display = type === 'LETTER' ? '' : 'none';

    const input = document.getElementById('sizeInput');
    input.type = type === 'NUMBER' ? 'number' : 'text';
    input.placeholder = type === 'NUMBER'
        ? 'Nhập số (vd: 36, 38, 40)...'
        : 'Nhập chữ (vd: XS, M, XXL)...';
    input.value = '';
    hideError();

    // Xóa các tag đã thêm vì khác loại
    clearAll(false);
}

// ══════════════════════════════════════════════════════
//  Validate input
// ══════════════════════════════════════════════════════
function validateSizeInput(input) {
    if (currentType === 'NUMBER') {
        // Chỉ cho nhập số
        input.value = input.value.replace(/[^0-9]/g, '');
    } else {
        // Chỉ cho nhập chữ + số + dấu gạch
        input.value = input.value.replace(/[^a-zA-Z0-9\-]/g, '').toUpperCase();
    }
    hideError();
}

function showError(msg) {
    const el = document.getElementById('inputError');
    el.textContent = msg;
    el.style.display = 'block';
}
function hideError() {
    document.getElementById('inputError').style.display = 'none';
}

// ══════════════════════════════════════════════════════
//  Thêm size từ input
// ══════════════════════════════════════════════════════
function addSize() {
    const input = document.getElementById('sizeInput');
    const val = input.value.trim().toUpperCase();

    if (!val) { showError('Vui lòng nhập giá trị size.'); return; }

    if (currentType === 'NUMBER' && !/^\d+$/.test(val)) {
        showError('Size số chỉ được chứa chữ số.'); return;
    }
    if (currentType === 'LETTER' && /^\d+$/.test(val)) {
        showError('Size chữ không được là số thuần túy.'); return;
    }

    if (addedSizes.has(val)) {
        showError(`Size "${val}" đã được thêm rồi.`); return;
    }

    createTag(val);
    addedSizes.add(val);
    input.value = '';
    input.focus();
    hideError();
    updateCount();
}

// ══════════════════════════════════════════════════════
//  Thêm từ preset chip
// ══════════════════════════════════════════════════════
function addPreset(val) {
    if (addedSizes.has(val)) {
        showError(`Size "${val}" đã được thêm rồi.`); return;
    }
    createTag(val);
    addedSizes.add(val);
    hideError();
    updateCount();
}

// ══════════════════════════════════════════════════════
//  Tạo tag DOM
// ══════════════════════════════════════════════════════
function createTag(val) {
    const container = document.getElementById('sizeTagContainer');
    document.getElementById('emptyHint').style.display = 'none';
    container.classList.add('has-items');

    const cssClass = currentType === 'LETTER' ? 'letter-tag' : 'number-tag';
    const icon = currentType === 'LETTER'
        ? '<i class="bi bi-fonts" style="font-size:0.75rem;"></i>'
        : '<i class="bi bi-hash"  style="font-size:0.75rem;"></i>';

    const tag = document.createElement('span');
    tag.className = `size-tag ${cssClass}`;
    tag.dataset.value = val;
    tag.innerHTML = `${icon} ${val}
        <button class="remove-btn" onclick="removeTag(this, '${val}')" title="Xóa">
            <i class="bi bi-x"></i>
        </button>`;
    container.appendChild(tag);
}

// ══════════════════════════════════════════════════════
//  Xóa tag
// ══════════════════════════════════════════════════════
function removeTag(btn, val) {
    btn.closest('.size-tag').remove();
    addedSizes.delete(val);
    updateCount();
    if (addedSizes.size === 0) {
        document.getElementById('emptyHint').style.display = '';
        document.getElementById('sizeTagContainer').classList.remove('has-items');
    }
}

// ══════════════════════════════════════════════════════
//  Xóa tất cả
// ══════════════════════════════════════════════════════
function clearAll(resetInput = true) {
    addedSizes.clear();
    const container = document.getElementById('sizeTagContainer');
    container.innerHTML = '<span class="empty-hint" id="emptyHint">Chưa có size nào được thêm</span>';
    container.classList.remove('has-items');
    if (resetInput) document.getElementById('sizeInput').value = '';
    hideError();
    updateCount();
}

// ══════════════════════════════════════════════════════
//  Cập nhật counter
// ══════════════════════════════════════════════════════
function updateCount() {
    const n = addedSizes.size;
    document.getElementById('tagCount').textContent = `${n} size`;
}

// ══════════════════════════════════════════════════════
//  Submit — inject hidden inputs rồi submit form
// ══════════════════════════════════════════════════════
function submitForm() {
    if (addedSizes.size === 0) {
        showError('Bạn chưa thêm size nào. Hãy thêm ít nhất 1 size trước khi lưu.'); return;
    }

    const container = document.getElementById('hiddenInputsContainer');
    container.innerHTML = '';
    addedSizes.forEach(val => {
        const inp = document.createElement('input');
        inp.type = 'hidden';
        inp.name = 'names';
        inp.value = val;
        container.appendChild(inp);
    });

    document.getElementById('sizeForm').submit();
}

// ══════════════════════════════════════════════════════
//  Init
// ══════════════════════════════════════════════════════
document.addEventListener('DOMContentLoaded', () => {
    selectType('LETTER');
});
