function bindReport() {
    const form = document.getElementById('report-form');
    const reportBtn = document.querySelector('.report-btn');
    const reportForm = document.querySelector('.report-form');
    const cancelReport = document.querySelector('.cancel-report');
    if (reportBtn && reportForm) {
        reportBtn.addEventListener('click', function () {
            reportForm.style.display = 'block';
            this.style.display = 'none';
            const detailInput = document.getElementById('report-detail');
            if (detailInput) detailInput.focus();
        });
    }
    if (cancelReport && reportForm && reportBtn) {
        cancelReport.addEventListener('click', function () {
            reportForm.style.display = 'none';
            reportBtn.style.display = 'block';
        });
    }
    if (!form) return;
    form.addEventListener('submit', async function (e) {
        e.preventDefault();
        const reportType = document.getElementById('report-type').value;
        const detail = document.getElementById('report-detail').value.trim();
        const contact = document.getElementById('report-contact').value.trim();
        if (!detail) { showMessage('\u8bf7\u586b\u5199\u95ee\u9898\u63cf\u8ff0'); return; }
        const submitBtn = form.querySelector('button[type="submit"]');
        try {
            setButtonLoading(submitBtn, true, '提交中...');
            await apiRequest('/reports', {
                method: 'POST',
                body: { reportType, detail, contact }
            });
            showMessage('\u63d0\u4ea4\u6210\u529f', 'success');
            form.reset();
            if (reportForm) reportForm.style.display = 'none';
            if (reportBtn) reportBtn.style.display = 'block';
        } catch (e) {
            showMessage(e.message);
        } finally {
            setButtonLoading(submitBtn, false);
        }
    });
}

function bindOriginPreview() {
    const trigger = document.getElementById('origin-preview-trigger');
    const modal = document.getElementById('originPreviewModal');
    const previewImage = document.getElementById('originPreviewImage');
    if (!trigger || !modal || !previewImage) return;

    const sourceImage = trigger.querySelector('img');
    if (!sourceImage) return;

    const openPreview = function () {
        previewImage.src = sourceImage.getAttribute('src') || '';
        previewImage.alt = sourceImage.getAttribute('alt') || '\u5b8b\u4ee3\u751f\u6d3b\u753b\u5377\u9ad8\u6e05\u9884\u89c8';
        modal.classList.add('active');
    };

    trigger.addEventListener('click', openPreview);
    trigger.addEventListener('keydown', function (e) {
        if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault();
            openPreview();
        }
    });
}

async function initOriginPage() {
    initBase();
    bindOriginPreview();
    bindReport();
}

document.addEventListener('DOMContentLoaded', initOriginPage);
