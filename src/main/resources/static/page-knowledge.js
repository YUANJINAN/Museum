const KNOWLEDGE_ACTIVE_CATEGORY_KEY = 'museum_knowledge_category';

function setKnowledgeState(container, message, color, withRetry) {
    if (!container) return;
    const safeMsg = escapeHtml(message || '');
    const textColor = color || '#666';
    const retryHtml = withRetry
        ? '<div style="margin-top:10px;"><button type="button" class="btn btn-secondary" id="knowledge-retry-btn">重试</button></div>'
        : '';
    container.innerHTML = `
        <div style="grid-column:1/-1; text-align:center; color:${textColor}; padding: 24px;">
            <div>${safeMsg}</div>
            ${retryHtml}
        </div>
    `;
    const retryBtn = document.getElementById('knowledge-retry-btn');
    if (retryBtn) {
        retryBtn.addEventListener('click', function () {
            const active = document.querySelector('.filter-item.active')?.getAttribute('data-category') || 'all';
            renderHerbs(active);
        });
    }
}

function openKnowledgeDetail(item) {
    const modal = document.getElementById('knowledgeDetailModal');
    if (!modal) return;
    const imageEl = document.getElementById('knowledgeDetailImage');
    const titleEl = document.getElementById('knowledgeDetailTitle');
    const categoryEl = document.getElementById('knowledgeDetailCategory');
    const dateEl = document.getElementById('knowledgeDetailDate');
    const descEl = document.getElementById('knowledgeDetailDesc');
    const imageUrl = item.imageUrl || './fyimage/背景.jpg';

    if (imageEl) imageEl.src = imageUrl;
    if (titleEl) titleEl.textContent = item.title || '未命名内容';
    if (categoryEl) categoryEl.textContent = item.categoryName || '未分类';
    if (dateEl) {
        const dateText = typeof formatDate === 'function' ? formatDate(item.createdAt) : '';
        dateEl.textContent = dateText ? `更新时间：${dateText}` : '';
    }
    if (descEl) descEl.textContent = item.description || '暂无详细介绍';

    modal.classList.add('active');
}

function bindKnowledgeCardEvents(card, item) {
    if (!card) return;
    card.setAttribute('role', 'button');
    card.setAttribute('tabindex', '0');
    card.addEventListener('click', function () {
        openKnowledgeDetail(item);
    });
    card.addEventListener('keydown', function (e) {
        if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault();
            openKnowledgeDetail(item);
        }
    });
}

async function renderHerbs(category) {
    const container = document.getElementById('herb-container');
    if (!container) return;
    if (typeof renderLoadingCards === 'function') {
        renderLoadingCards(container, 6, 'herb-card');
    } else {
        setKnowledgeState(container, '加载中...');
    }
    const categoryParam = category === 'all' ? '' : category;
    sessionStorage.setItem(KNOWLEDGE_ACTIVE_CATEGORY_KEY, category || 'all');
    try {
        const items = await apiRequest(`/knowledge/items?category=${encodeURIComponent(categoryParam)}`);
        container.innerHTML = '';
        if (!items || items.length === 0) {
            setKnowledgeState(container, '暂无内容');
            return;
        }

        items.forEach(item => {
            const card = document.createElement('div');
            card.className = 'herb-card';
            const imageUrl = item.imageUrl || './fyimage/背景.jpg';
            card.innerHTML = `
                <div class="herb-image"><img src="${escapeHtml(imageUrl)}" alt="${escapeHtml(item.title || '')}" /></div>
                <div class="herb-info">
                    <div class="herb-name">${escapeHtml(item.title || '')}</div>
                    <div class="herb-category">${escapeHtml(item.categoryName || '未分类')}</div>
                    <div class="herb-effect">${escapeHtml(item.description || '')}</div>
                </div>
            `;
            bindKnowledgeCardEvents(card, item);
            container.appendChild(card);
        });

        if (typeof applyImageFill === 'function') {
            applyImageFill(container);
        }
    } catch (e) {
        setKnowledgeState(container, '请求失败，请稍后重试', '#c00', true);
    }
}

async function loadKnowledgeCategories() {
    const container = document.querySelector('.filter-container');
    if (!container) return;
    try {
        const categories = await apiRequest('/knowledge/categories');
        if (categories && categories.length > 0) {
            const items = ['<div class="filter-item active" data-category="all">全部</div>'];
            categories.forEach(cat => {
                items.push(`<div class="filter-item" data-category="${escapeHtml(cat.code)}">${escapeHtml(cat.name)}</div>`);
            });
            container.innerHTML = items.join('');
        }
    } catch (e) {
        // keep static filters
    }
    bindKnowledgeFilters();
}

function bindKnowledgeFilters() {
    document.querySelectorAll('.filter-item').forEach(item => {
        item.addEventListener('click', function () {
            document.querySelectorAll('.filter-item').forEach(i => i.classList.remove('active'));
            this.classList.add('active');
            const category = this.getAttribute('data-category');
            renderHerbs(category);
        });
    });
}

function activateKnowledgeCategory(category) {
    const target = document.querySelector(`.filter-item[data-category="${category}"]`);
    if (!target) return false;
    document.querySelectorAll('.filter-item').forEach(i => i.classList.remove('active'));
    target.classList.add('active');
    return true;
}

async function initKnowledgePage() {
    initBase();
    await loadKnowledgeCategories();
    const saved = sessionStorage.getItem(KNOWLEDGE_ACTIVE_CATEGORY_KEY) || 'all';
    const activeOk = activateKnowledgeCategory(saved);
    await renderHerbs(activeOk ? saved : 'all');
}

document.addEventListener('DOMContentLoaded', initKnowledgePage);
