const CUSTOM_ACTIVE_TAB_KEY = 'museum_custom_active_tab';
const CUSTOM_TAB_IDS = ['custom-workbench-tab', 'custom-resource-tab', 'custom-orders-tab'];
const CUSTOM_AI_IMAGE_SIZE_LABEL = '1024 × 1024';
const customState = {
    templates: [],
    selectedTemplate: null,
    myOrders: [],
    ordersLoaded: false,
    latestAiDraft: null,
    latestAiImage: null,
    latestAiImageTask: null,
    aiImagePollTimer: null,
    savedAiPayload: null
};

function formatCustomMoney(value) {
    if (value === null || value === undefined || value === '') {
        return '-';
    }
    const amount = Number(value);
    if (!Number.isFinite(amount)) {
        return String(value);
    }
    return Number.isInteger(amount) ? `¥${amount}` : `¥${amount.toFixed(2)}`;
}

function formatCustomOrderStatus(status) {
    const map = {
        SUBMITTED: '待需求对接',
        MATCHED: '已完成匹配',
        DESIGNING: '方案设计中',
        PRODUCING: '制作中',
        QUALITY_CHECK: '质检中',
        SHIPPED: '已发货',
        COMPLETED: '已完成',
        CANCELLED: '已取消'
    };
    return map[String(status || '').toUpperCase()] || (status || '-');
}

function customStatusClass(status) {
    const key = String(status || '').toUpperCase();
    if (key === 'COMPLETED') return 'finished';
    if (key === 'CANCELLED') return 'cancelled';
    if (key === 'MATCHED' || key === 'DESIGNING' || key === 'PRODUCING' || key === 'QUALITY_CHECK' || key === 'SHIPPED') {
        return 'paid';
    }
    return 'created';
}

function normalizeCustomTabId(tabId) {
    return CUSTOM_TAB_IDS.includes(tabId) ? tabId : 'custom-workbench-tab';
}

function asArray(value) {
    return Array.isArray(value) ? value : [];
}

function renderEmptyHtml(message) {
    return `<div class="empty-state">${escapeHtml(message || '暂无数据')}</div>`;
}

function renderChipList(items, listClass, itemClass) {
    const list = asArray(items).filter(Boolean);
    if (!list.length) {
        return '';
    }
    return `
        <div class="${listClass}">
            ${list.map(item => `<span class="${itemClass}">${escapeHtml(item)}</span>`).join('')}
        </div>
    `;
}

function renderStageCardsMarkup(stages, extraCardClass) {
    const list = asArray(stages);
    if (!list.length) {
        return '';
    }
    return list.map(stage => {
        const state = String(stage.state || 'waiting').toLowerCase();
        const extraClass = extraCardClass ? ` ${extraCardClass}` : '';
        return `
            <article class="custom-stage-card state-${state}${extraClass}">
                <div class="custom-stage-card-top">
                    <div class="custom-stage-card-title">${escapeHtml(stage.title || '-')}</div>
                    <span class="custom-stage-state state-${state}">${escapeHtml(stage.owner || '-')}</span>
                </div>
                <div class="custom-stage-card-text">${escapeHtml(stage.description || '暂无说明')}</div>
                <div class="custom-stage-card-result">${escapeHtml(stage.deliverable || '暂无阶段成果')}</div>
            </article>
        `;
    }).join('');
}

function setCustomActiveTab(tabId) {
    const nextTabId = normalizeCustomTabId(tabId);
    sessionStorage.setItem(CUSTOM_ACTIVE_TAB_KEY, nextTabId);
    document.querySelectorAll('#custom-platform .product-tab-btn').forEach(button => {
        button.classList.toggle('active', button.getAttribute('data-tab') === nextTabId);
    });
    document.querySelectorAll('#custom-platform .product-tab-content').forEach(content => {
        content.classList.toggle('active', content.id === nextTabId);
    });
    return nextTabId;
}

async function switchCustomTab(tabId, options) {
    const nextTabId = setCustomActiveTab(tabId);
    const opts = options || {};
    if (nextTabId === 'custom-orders-tab' && (opts.forceReload || !customState.ordersLoaded)) {
        await loadMyCustomOrders();
    }
    return nextTabId;
}

function bindCustomTabs() {
    document.querySelectorAll('#custom-platform .product-tab-btn').forEach(button => {
        button.addEventListener('click', async function () {
            await switchCustomTab(this.getAttribute('data-tab'));
        });
    });
    document.querySelectorAll('#custom-platform [data-tab-target]').forEach(button => {
        button.addEventListener('click', async function () {
            await switchCustomTab(this.getAttribute('data-tab-target'));
        });
    });
}

function updateTemplateSelectionViews(template) {
    const title = template ? (template.name || '未命名模板') : '未选择';
    const meta = template
        ? `关联技艺：${template.categoryName || '-'} | 参考价：${formatCustomMoney(template.basePrice)}`
        : '';

    const workbenchTitle = document.getElementById('custom-selection-title');
    const workbenchMeta = document.getElementById('custom-selection-meta');
    if (workbenchTitle) workbenchTitle.textContent = title;
    if (workbenchMeta) {
        workbenchMeta.textContent = meta || '请先从左侧选择模板，再填写定制需求。';
    }

    const resourceTitle = document.getElementById('custom-resource-selection-title');
    const resourceMeta = document.getElementById('custom-resource-selection-meta');
    if (resourceTitle) resourceTitle.textContent = title;
    if (resourceMeta) {
        resourceMeta.textContent = meta || '请选择模板后查看对应知识资源。';
    }
}

function renderTemplateInsightBoards(template) {
    const aiBoard = document.getElementById('custom-template-ai-board');
    const moduleBoard = document.getElementById('custom-template-module-board');
    if (!aiBoard || !moduleBoard) return;

    if (!template) {
        aiBoard.innerHTML = renderEmptyHtml('请选择模板后查看 AI 设计能力');
        moduleBoard.innerHTML = renderEmptyHtml('请选择模板后查看模块化工序');
        return;
    }

    aiBoard.innerHTML = `
        <div class="custom-board-card">
            <div class="custom-board-title">AI 设计能力</div>
            <div class="custom-board-text">${escapeHtml(template.aiSummary || 'AI 会根据当前模板与需求生成多版设计方向。')}</div>
            ${renderChipList(template.batchCapabilities, 'custom-chip-list', 'custom-chip')}
            <div class="custom-board-note">${escapeHtml(template.platformSummary || '平台会联动知识资源、需求表单与订单流转信息。')}</div>
        </div>
    `;

    moduleBoard.innerHTML = `
        <div class="custom-board-card">
            <div class="custom-board-title">模块化生产路径</div>
            <div class="custom-board-text">${escapeHtml(template.modularSummary || '当前模板尚未配置模块化工序说明。')}</div>
            ${renderChipList(template.productionModules, 'custom-chip-list', 'custom-chip custom-chip-module')}
        </div>
    `;
}

function renderAiDraftResult(draft) {
    const container = document.getElementById('custom-ai-result');
    if (!container) return;

    if (!draft) {
        container.innerHTML = renderEmptyHtml('选择模板并填写基础创意后，可在这里生成 AI 文案方案。');
        return;
    }

    const keywords = asArray(draft.keywords);
    container.innerHTML = `
        <div class="custom-ai-card">
            <div class="custom-ai-card-top">
                <div class="custom-board-title">AI 文案方案</div>
                <div class="custom-ai-model">${escapeHtml(draft.model || '模型未标识')}</div>
            </div>
            <div class="custom-ai-field">
                <div class="custom-ai-label">作品名称建议</div>
                <div class="custom-ai-text">${escapeHtml(draft.titleSuggestion || '-')}</div>
            </div>
            <div class="custom-ai-field">
                <div class="custom-ai-label">设计文案</div>
                <div class="custom-ai-text">${escapeHtml(draft.sellingCopy || '-')}</div>
            </div>
            <div class="custom-ai-field">
                <div class="custom-ai-label">设计提示词</div>
                <div class="custom-ai-text">${escapeHtml(draft.designPrompt || '-')}</div>
            </div>
            <div class="custom-ai-field">
                <div class="custom-ai-label">工艺执行提示</div>
                <div class="custom-ai-text">${escapeHtml(draft.craftPrompt || '-')}</div>
            </div>
            <div class="custom-ai-field">
                <div class="custom-ai-label">包装建议</div>
                <div class="custom-ai-text">${escapeHtml(draft.packagingSuggestion || '-')}</div>
            </div>
            ${renderChipList(keywords, 'custom-chip-list', 'custom-chip')}
        </div>
    `;
}

function renderAiImageResult(image) {
    const container = document.getElementById('custom-ai-image-result');
    if (!container) return;

    if (!image || !image.imageDataUrl) {
        container.innerHTML = renderEmptyHtml('生成草图图像后，这里会展示文创概念草图。');
        return;
    }

    container.innerHTML = `
        <div class="custom-ai-card custom-ai-image-card">
            <div class="custom-ai-image-shell">
                <div class="custom-ai-image-stage">
                    <div class="custom-ai-preview">
                        <img src="${escapeHtml(image.imageDataUrl)}" alt="AI 文创草图">
                    </div>
                </div>
                <div class="custom-ai-image-side">
                    <div class="custom-board-title">AI 文创草图</div>
                    <div class="custom-ai-note">当前草图按固定方形画幅生成，便于后续订单留档、打样对照与完整展示。</div>
                    <div class="custom-ai-image-badges">
                        <div class="custom-ai-model">${escapeHtml(image.model || '模型未标识')}</div>
                        <div class="custom-ai-model custom-ai-format">${CUSTOM_AI_IMAGE_SIZE_LABEL}</div>
                    </div>
                </div>
            </div>
        </div>
    `;
}

function formatAiImageTaskStatus(status) {
    const map = {
        PENDING: '已提交',
        RUNNING: '生成中',
        SUCCEEDED: '已完成',
        FAILED: '生成失败'
    };
    return map[String(status || '').toUpperCase()] || '处理中';
}

function stopAiImagePolling() {
    if (customState.aiImagePollTimer) {
        clearTimeout(customState.aiImagePollTimer);
    }
    customState.aiImagePollTimer = null;
    customState.latestAiImageTask = null;
}

function renderAiImageTaskStatus(task) {
    const container = document.getElementById('custom-ai-image-result');
    if (!container) return;

    if (!task || !task.taskId) {
        renderAiImageResult(null);
        return;
    }

    const statusText = formatAiImageTaskStatus(task.status);
    const detailText = task.message || '草图正在后台生成，可稍后自动刷新查看结果。';
    container.innerHTML = `
        <div class="custom-ai-card custom-ai-image-card">
            <div class="custom-ai-image-shell">
                <div class="custom-ai-image-stage">
                    <div class="custom-ai-preview custom-ai-preview-placeholder">
                        <div class="custom-ai-preview-state">
                            <div class="custom-ai-preview-state-badge">${escapeHtml(statusText)}</div>
                            <div class="custom-ai-preview-state-text">正在生成固定方形画幅草图</div>
                        </div>
                    </div>
                </div>
                <div class="custom-ai-image-side">
                    <div class="custom-board-title">AI 文创草图</div>
                    <div class="custom-ai-note">${escapeHtml(detailText)}</div>
                    <div class="custom-ai-image-badges">
                        <div class="custom-ai-model">${escapeHtml(statusText)}</div>
                        <div class="custom-ai-model custom-ai-format">${CUSTOM_AI_IMAGE_SIZE_LABEL}</div>
                    </div>
                    <div class="custom-ai-field">
                        <div class="custom-ai-label">任务编号</div>
                        <div class="custom-ai-text">${escapeHtml(task.taskId)}</div>
                    </div>
                </div>
            </div>
        </div>
    `;
}

function scheduleAiImageTaskPoll(taskId, button, delayMs) {
    const waitMs = Math.max(1000, Number(delayMs) || 2000);
    if (customState.aiImagePollTimer) {
        clearTimeout(customState.aiImagePollTimer);
    }
    customState.aiImagePollTimer = setTimeout(async function () {
        try {
            const task = await apiRequest(`/custom/ai/image/${encodeURIComponent(taskId)}`);
            handleAiImageTaskUpdate(task, button);
        } catch (e) {
            stopAiImagePolling();
            customState.latestAiImage = null;
            customState.savedAiPayload = null;
            renderAiSaveState();
            renderAiImageResult(null);
            showMessage(e.message || '草图任务查询失败');
            setButtonLoading(button, false);
        }
    }, waitMs);
}

function handleAiImageTaskUpdate(task, button) {
    const status = String(task?.status || '').toUpperCase();
    customState.latestAiImageTask = task || null;

    if (status === 'SUCCEEDED' && task?.result?.imageDataUrl) {
        stopAiImagePolling();
        customState.latestAiImage = task.result;
        customState.savedAiPayload = null;
        renderAiImageResult(task.result);
        renderAiSaveState('AI 草图已生成，如需随订单保存，请点击“一键保存进订单”。');
        showMessage('AI 文创草图已生成');
        setButtonLoading(button, false);
        return;
    }

    if (status === 'FAILED') {
        stopAiImagePolling();
        customState.latestAiImage = null;
        customState.savedAiPayload = null;
        renderAiImageTaskStatus(task);
        renderAiSaveState();
        showMessage(task.message || 'AI 草图生成失败');
        setButtonLoading(button, false);
        return;
    }

    renderAiImageTaskStatus(task);
    renderAiSaveState('AI 草图正在后台生成，结果完成后会自动刷新。');
    scheduleAiImageTaskPoll(task.taskId, button, task.pollAfterMs);
}

function renderAiSaveState(message) {
    const hint = document.getElementById('custom-ai-save-hint');
    if (!hint) return;

    let text = message;
    let state = '';
    if (!text) {
        if (customState.savedAiPayload) {
            state = 'saved';
            text = '当前 AI 文案与草图已保存到待提交订单，提交后会随订单一起存档。';
        } else if (customState.latestAiImageTask) {
            state = 'pending';
            text = 'AI 草图正在后台生成，无需停留在当前页面等待，完成后可继续保存到订单。';
        } else if (customState.latestAiDraft || customState.latestAiImage) {
            state = 'saved';
            text = '当前 AI 结果会在提交订单时自动随单存档，如需锁定当前版本可点击“一键保存进订单”。';
        } else {
            text = '生成 AI 结果后，可点击“一键保存进订单”，提交后会随订单一起存档。';
        }
    }

    hint.className = `custom-ai-save-hint${state ? ` ${state}` : ''}`;
    hint.textContent = text;
}

function clearCustomAiState() {
    stopAiImagePolling();
    customState.latestAiDraft = null;
    customState.latestAiImage = null;
    customState.latestAiImageTask = null;
    customState.savedAiPayload = null;
    renderAiDraftResult(null);
    renderAiImageResult(null);
    renderAiSaveState();
}

function buildSavedAiPayload() {
    const draft = customState.latestAiDraft || null;
    const image = customState.latestAiImage || null;
    const keywords = asArray(draft && draft.keywords).filter(Boolean);
    const hasDraft = draft && (draft.titleSuggestion || draft.sellingCopy || draft.designPrompt || draft.craftPrompt || draft.packagingSuggestion || keywords.length);
    const hasImage = image && (image.imageDataUrl || image.usedPrompt || image.revisedPrompt);
    if (!hasDraft && !hasImage) {
        return null;
    }

    return {
        aiTitleSuggestion: draft?.titleSuggestion || null,
        aiSellingCopy: draft?.sellingCopy || null,
        aiDesignPrompt: draft?.designPrompt || null,
        aiCraftPrompt: draft?.craftPrompt || null,
        aiPackagingSuggestion: draft?.packagingSuggestion || null,
        aiKeywords: keywords,
        aiModel: draft?.model || null,
        aiRequestId: draft?.requestId || null,
        aiImagePrompt: image?.usedPrompt || draft?.designPrompt || null,
        aiImageRevisedPrompt: image?.revisedPrompt || null,
        aiImageDataUrl: image?.imageDataUrl || null,
        aiImageModel: image?.model || null,
        aiImageRequestId: image?.requestId || null
    };
}

function resolveOrderAiPayload() {
    return customState.savedAiPayload || buildSavedAiPayload();
}

function collectAiDraftPayload() {
    if (!customState.selectedTemplate) {
        return null;
    }
    return {
        templateId: Number(document.getElementById('custom-template-id').value || customState.selectedTemplate.id),
        customTitle: (document.getElementById('custom-title').value || '').trim(),
        culturalIdea: (document.getElementById('custom-idea').value || '').trim(),
        culturalElements: (document.getElementById('custom-elements').value || '').trim(),
        assetDescription: (document.getElementById('custom-assets').value || '').trim(),
        colorScheme: (document.getElementById('custom-color').value || '').trim(),
        sizeNote: (document.getElementById('custom-size').value || '').trim()
    };
}

function collectAiImagePayload() {
    const payload = collectAiDraftPayload();
    if (!payload) {
        return null;
    }
    payload.prompt = customState.latestAiDraft?.designPrompt || '';
    return payload;
}

function hydrateFormWithAiDraft(draft) {
    if (!draft) return;

    const titleInput = document.getElementById('custom-title');
    const ideaInput = document.getElementById('custom-idea');
    const elementsInput = document.getElementById('custom-elements');
    const assetsInput = document.getElementById('custom-assets');

    if (titleInput && !titleInput.value.trim() && draft.titleSuggestion) {
        titleInput.value = draft.titleSuggestion;
    }
    if (ideaInput && !ideaInput.value.trim() && draft.sellingCopy) {
        ideaInput.value = draft.sellingCopy;
    }
    if (elementsInput && !elementsInput.value.trim() && Array.isArray(draft.keywords) && draft.keywords.length) {
        elementsInput.value = draft.keywords.join('、');
    }
    if (assetsInput && !assetsInput.value.trim() && draft.designPrompt) {
        assetsInput.value = draft.designPrompt;
    }
}

function renderCustomTemplates() {
    const container = document.getElementById('custom-template-grid');
    if (!container) return;
    container.innerHTML = '';
    if (!customState.templates.length) {
        renderEmpty(container, '暂无定制模板');
        return;
    }

    customState.templates.forEach(template => {
        const isSelected = customState.selectedTemplate && String(customState.selectedTemplate.id) === String(template.id);
        const summaryText = template.resourceSummary || template.description || '适合结合平台知识资源进行再设计。';
        const actionText = isSelected ? '已选中' : '点击选择';
        const safeImageUrl = escapeHtml(template.imageUrl || '');
        const card = document.createElement('button');
        card.type = 'button';
        card.className = `custom-template-card${isSelected ? ' active' : ''}`;
        card.dataset.id = String(template.id);
        card.innerHTML = `
            <div class="custom-template-image"><img src="${safeImageUrl}" alt=""></div>
            <div class="custom-template-body">
                <div class="custom-template-head">
                    <div class="custom-template-head-main">
                        <div class="custom-template-tag">${escapeHtml(template.categoryName || '未分类')}</div>
                        <div class="custom-template-name">${escapeHtml(template.name || '')}</div>
                    </div>
                    <div class="custom-template-state${isSelected ? ' selected' : ''}">${actionText}</div>
                </div>
                <div class="custom-template-desc">${escapeHtml(template.description || '暂无模板说明')}</div>
                <div class="custom-template-meta">
                    <span class="custom-template-chip">参考价 ${escapeHtml(formatCustomMoney(template.basePrice))}</span>
                    <span class="custom-template-chip">${escapeHtml(template.materialGuide || '支持上传图像、文字和草图素材')}</span>
                </div>
                <div class="custom-template-summary">${escapeHtml(summaryText)}</div>
                <div class="custom-template-insight">
                    <div class="custom-template-mini-label">AI 设计引擎</div>
                    <div class="custom-template-insight-text">${escapeHtml(template.aiSummary || 'AI 会为当前模板生成多版设计方向。')}</div>
                </div>
                ${renderChipList(template.batchCapabilities, 'custom-template-capability-list', 'custom-template-capability')}
                <div class="custom-template-insight custom-template-module-box">
                    <div class="custom-template-mini-label">模块化工序</div>
                    <div class="custom-template-insight-text">${escapeHtml(template.modularSummary || '暂无模块化工序说明')}</div>
                </div>
                <div class="custom-template-footer">
                    <span>匹配技艺：${escapeHtml(template.categoryName || '未分类')}</span>
                    <span>选择后自动同步到右侧表单</span>
                </div>
            </div>
        `;
        card.addEventListener('click', function () {
            selectCustomTemplate(template.id);
        });
        container.appendChild(card);
    });

    if (typeof applyImageFill === 'function') {
        applyImageFill(container);
    }
}

async function selectCustomTemplate(templateId) {
    const selected = customState.templates.find(item => String(item.id) === String(templateId));
    if (!selected) return;
    customState.selectedTemplate = selected;

    const templateIdInput = document.getElementById('custom-template-id');
    if (templateIdInput) {
        templateIdInput.value = String(selected.id || '');
    }

    updateTemplateSelectionViews(selected);
    renderCustomTemplates();
    renderTemplateInsightBoards(selected);
    clearCustomAiState();
    await loadKnowledgeForTemplate(selected);
}

async function loadCustomTemplates() {
    const container = document.getElementById('custom-template-grid');
    if (container && typeof renderLoadingCards === 'function') {
        renderLoadingCards(container, 4, 'product-card');
    }

    const templates = await apiRequest('/custom/templates');
    customState.templates = Array.isArray(templates) ? templates : [];

    const countEl = document.getElementById('custom-template-count');
    if (countEl) {
        countEl.textContent = String(customState.templates.length);
    }

    renderCustomTemplates();
    if (!customState.templates.length) {
        updateTemplateSelectionViews(null);
        renderTemplateInsightBoards(null);
        await loadKnowledgeForTemplate(null);
        return;
    }
    if (!customState.selectedTemplate) {
        await selectCustomTemplate(customState.templates[0].id);
    }
}

async function loadKnowledgeForTemplate(template) {
    const summaryContainer = document.getElementById('custom-resource-summary');
    const listContainer = document.getElementById('custom-knowledge-list');
    if (!summaryContainer || !listContainer) return;

    if (!template) {
        renderEmpty(summaryContainer, '请选择一个定制模板');
        renderEmpty(listContainer, '请选择模板后查看知识条目');
        renderTemplateInsightBoards(null);
        return;
    }

    summaryContainer.innerHTML = `
        <div class="custom-resource-card">
            <div class="custom-resource-title">${escapeHtml(template.categoryName || '-')}</div>
            <div class="custom-resource-text">${escapeHtml(template.resourceSummary || template.description || '暂无资源摘要')}</div>
            <div class="custom-resource-tip">模板建议素材：${escapeHtml(template.materialGuide || '可上传图片、文案、图样等素材')}</div>
        </div>
    `;
    renderTemplateInsightBoards(template);

    if (!template.categoryCode) {
        renderEmpty(listContainer, '当前模板未关联知识分类');
        return;
    }

    if (typeof renderLoadingCards === 'function') {
        renderLoadingCards(listContainer, 2, 'news-card');
    }

    try {
        const items = await apiRequest(`/knowledge/items?category=${encodeURIComponent(template.categoryCode)}`);
        if (!Array.isArray(items) || items.length === 0) {
            renderEmpty(listContainer, '当前技艺暂未配置更多知识条目');
            return;
        }
        listContainer.innerHTML = items.slice(0, 4).map(item => `
            <div class="custom-knowledge-card">
                <div class="custom-knowledge-title">${escapeHtml(item.title || '-')}</div>
                <div class="custom-knowledge-desc">${escapeHtml(item.description || '暂无简介')}</div>
            </div>
        `).join('');
    } catch (e) {
        renderEmpty(listContainer, e.message || '加载知识资源失败');
    }
}

function bindCustomAiDraft() {
    const button = document.getElementById('custom-ai-generate-btn');
    if (!button) return;

    button.addEventListener('click', async function () {
        if (!appState.token) {
            showMessage('请先登录后再使用 AI 文案生成');
            return;
        }
        if (!customState.selectedTemplate) {
            showMessage('请先选择定制模板');
            return;
        }

        const payload = collectAiDraftPayload();
        const resultContainer = document.getElementById('custom-ai-result');
        if (resultContainer && typeof renderLoadingCards === 'function') {
            renderLoadingCards(resultContainer, 1, 'news-card');
        }

        customState.latestAiDraft = null;
        customState.savedAiPayload = null;
        renderAiSaveState();
        setButtonLoading(this, true, '生成中...');
        try {
            const draft = await apiRequest('/custom/ai/draft', {
                method: 'POST',
                body: payload
            });
            customState.latestAiDraft = draft;
            renderAiDraftResult(draft);
            hydrateFormWithAiDraft(draft);
            renderAiSaveState('AI 文案已更新，如需随订单保存，请点击“一键保存进订单”。');
            showMessage('AI 文案方案已生成');
        } catch (e) {
            if (resultContainer) {
                resultContainer.innerHTML = renderEmptyHtml(e.message || 'AI 文案生成失败');
            }
            customState.latestAiDraft = null;
            customState.savedAiPayload = null;
            renderAiSaveState();
            showMessage(e.message || 'AI 文案生成失败');
        } finally {
            setButtonLoading(this, false);
        }
    });
}

function bindCustomAiImage() {
    const button = document.getElementById('custom-ai-image-btn');
    if (!button) return;

    button.addEventListener('click', async function () {
        if (!appState.token) {
            showMessage('请先登录后再使用 AI 草图生成');
            return;
        }
        if (!customState.selectedTemplate) {
            showMessage('请先选择定制模板');
            return;
        }

        const payload = collectAiImagePayload();
        const resultContainer = document.getElementById('custom-ai-image-result');
        if (resultContainer && typeof renderLoadingCards === 'function') {
            renderLoadingCards(resultContainer, 1, 'news-card');
        }

        stopAiImagePolling();
        customState.latestAiImage = null;
        customState.savedAiPayload = null;
        renderAiSaveState();
        setButtonLoading(this, true, '生成中...');
        try {
            const task = await apiRequest('/custom/ai/image', {
                method: 'POST',
                body: payload
            });
            customState.latestAiImageTask = task;
            renderAiImageTaskStatus(task);
            renderAiSaveState('AI 草图任务已提交，正在后台生成。');
            showMessage('AI 草图任务已提交，正在后台生成');
            handleAiImageTaskUpdate(task, this);
        } catch (e) {
            if (resultContainer) {
                resultContainer.innerHTML = renderEmptyHtml(e.message || 'AI 草图生成失败');
            }
            stopAiImagePolling();
            customState.latestAiImage = null;
            customState.savedAiPayload = null;
            renderAiSaveState();
            showMessage(e.message || 'AI 草图生成失败');
            setButtonLoading(this, false);
        }
    });
}

function bindCustomAiSave() {
    const button = document.getElementById('custom-ai-save-btn');
    if (!button) return;

    button.addEventListener('click', function () {
        const payload = buildSavedAiPayload();
        if (!payload) {
            showMessage('请先生成 AI 文案或草图');
            return;
        }
        customState.savedAiPayload = payload;
        renderAiSaveState();
        showMessage('AI 结果已保存到待提交订单');
    });
}

function renderCustomOrderInfoCard(title, items) {
    const safeItems = asArray(items).filter(item => item && item.label);
    if (!safeItems.length) {
        return '';
    }
    return `
        <section class="custom-order-info-card">
            <div class="custom-order-info-title">${escapeHtml(title || '')}</div>
            <div class="custom-order-info-list">
                ${safeItems.map(item => `
                    <div class="custom-order-info-item">
                        <div class="custom-order-info-label">${escapeHtml(item.label || '')}</div>
                        <div class="custom-order-info-value">${escapeHtml(item.value ?? '-')}</div>
                    </div>
                `).join('')}
            </div>
        </section>
    `;
}

function renderCustomOrderSummary(items) {
    const safeItems = asArray(items).filter(item => item && item.label && item.value);
    if (!safeItems.length) {
        return '';
    }
    return `
        <div class="custom-order-summary">
            ${safeItems.map(item => `
                <div class="custom-order-chip">
                    <div class="custom-order-chip-label">${escapeHtml(item.label)}</div>
                    <div class="custom-order-chip-value">${escapeHtml(item.value)}</div>
                </div>
            `).join('')}
        </div>
    `;
}

function renderCustomOrderImageCard(order) {
    if (!order?.aiImageDataUrl) {
        return '';
    }
    return `
        <section class="custom-order-image-card">
            <div class="custom-order-image-shell">
                <div class="custom-order-image-stage">
                    <div class="custom-order-image-frame">
                        <img src="${escapeHtml(order.aiImageDataUrl)}" alt="订单 AI 参考图">
                    </div>
                </div>
                <div class="custom-order-image-side">
                    <div class="custom-order-info-title">AI 参考图</div>
                    <div class="custom-order-image-note">订单已保存固定方形画幅草图，用于方案确认、打样沟通和后续制作复核。</div>
                    <div class="custom-order-image-badges">
                        <div class="custom-order-image-meta">${escapeHtml(order.aiImageModel || 'AI 模型未标识')}</div>
                        <div class="custom-order-image-meta">${CUSTOM_AI_IMAGE_SIZE_LABEL}</div>
                    </div>
                </div>
            </div>
        </section>
    `;
}

function renderCustomOrders() {
    const container = document.getElementById('custom-orders-list');
    if (!container) return;
    container.innerHTML = '';

    const countEl = document.getElementById('custom-order-count');
    if (countEl) {
        countEl.textContent = String(customState.myOrders.length);
    }

    if (!customState.myOrders.length) {
        renderEmpty(container, appState.token ? '暂无定制订单' : '登录后可查看你的定制订单');
        return;
    }

    const list = document.createElement('div');
    list.className = 'custom-order-list';

    customState.myOrders.forEach(order => {
        const badgeClass = customStatusClass(order.status);
        const summaryMarkup = renderCustomOrderSummary([
            { label: '所属技艺', value: order.categoryName || '-' },
            { label: '数量', value: `${order.quantity || 1}件` },
            { label: '预算', value: formatCustomMoney(order.budget) },
            { label: '协同角色', value: order.artisanName || order.inheritorName || '待匹配' }
        ]);
        const imageCardMarkup = renderCustomOrderImageCard(order);
        const infoCards = [
            renderCustomOrderInfoCard('订单概览', [
                { label: '所属技艺', value: order.categoryName || '-' },
                { label: '定制模板', value: order.templateName || '-' },
                { label: '数量', value: order.quantity || 1 },
                { label: '订单状态', value: formatCustomOrderStatus(order.status) }
            ]),
            renderCustomOrderInfoCard('创意与规格', [
                { label: '文化创意', value: order.culturalIdea || '-' },
                { label: '文化元素', value: order.culturalElements || '-' },
                { label: '素材说明', value: order.assetDescription || '-' },
                { label: '配色 / 规格', value: `${order.colorScheme || '-'} / ${order.sizeNote || '-'}` }
            ]),
            renderCustomOrderInfoCard('协同与报价', [
                { label: '预算 / 参考价', value: `${formatCustomMoney(order.budget)} / ${formatCustomMoney(order.estimatedPrice)}` },
                { label: '传承人', value: order.inheritorName || '待匹配' },
                { label: '工匠', value: order.artisanName || '待派工' },
                { label: '匹配说明', value: order.matchingNote || '-' }
            ]),
            renderCustomOrderInfoCard('收货信息', [
                { label: '收货人', value: order.receiverName || '-' },
                { label: '联系电话', value: order.receiverPhone || '-' },
                { label: '收货地址', value: order.receiverAddress || '-' }
            ])
        ].filter(Boolean).join('');
        const card = document.createElement('article');
        card.className = `news-card custom-order-card custom-order-status-${badgeClass}`;
        card.innerHTML = `
            <div class="custom-order-head">
                <div class="custom-order-head-main">
                    <div class="custom-order-kicker">定制订单</div>
                    <div class="news-title">${escapeHtml(order.customTitle || order.templateName || '-')}</div>
                    <div class="custom-order-subtitle">订单号：${escapeHtml(order.orderNo || '-')} | 模板：${escapeHtml(order.templateName || '-')}</div>
                    ${summaryMarkup}
                </div>
                <div class="custom-order-head-side">
                    <div class="news-date">下单时间：${escapeHtml(formatDate(order.createdAt) || '-')}</div>
                    <span class="order-status-badge ${badgeClass}">${escapeHtml(formatCustomOrderStatus(order.status))}</span>
                </div>
            </div>
            <div class="custom-order-phase">
                <div class="custom-order-phase-label">当前阶段</div>
                <div class="custom-order-phase-title">${escapeHtml(order.currentStageName || '待处理')}</div>
                <div class="custom-order-phase-text">${escapeHtml(order.currentStageDeliverable || order.matchingNote || '暂无阶段成果')}</div>
            </div>
            <div class="custom-order-meta-grid">
                ${imageCardMarkup}
                ${infoCards}
            </div>
        `;
        list.appendChild(card);
    });

    container.appendChild(list);
}

async function loadMyCustomOrders() {
    const container = document.getElementById('custom-orders-list');
    if (!container) return;

    if (!appState.token) {
        customState.myOrders = [];
        customState.ordersLoaded = true;
        renderCustomOrders();
        return;
    }

    if (typeof renderLoadingCards === 'function') {
        renderLoadingCards(container, 2, 'news-card');
    }

    try {
        const orders = await apiRequest('/custom/orders/mine');
        customState.myOrders = Array.isArray(orders) ? orders : [];
        customState.ordersLoaded = true;
        renderCustomOrders();
    } catch (e) {
        customState.ordersLoaded = false;
        customState.myOrders = [];
        const countEl = document.getElementById('custom-order-count');
        if (countEl) {
            countEl.textContent = '0';
        }
        renderEmpty(container, e.message || '加载定制订单失败');
    }
}

function hydrateReceiverDefaults() {
    const nameInput = document.getElementById('custom-receiver-name');
    const phoneInput = document.getElementById('custom-receiver-phone');
    const quantityInput = document.getElementById('custom-quantity');

    if (nameInput && appState.user) {
        nameInput.value = appState.user.displayName || appState.user.username || '';
    }
    if (phoneInput && appState.user) {
        phoneInput.value = appState.user.phone || '';
    }
    if (quantityInput && !quantityInput.value) {
        quantityInput.value = '1';
    }
}

function bindCustomOrderForm() {
    const form = document.getElementById('custom-order-form');
    if (!form) return;

    form.addEventListener('submit', async function (e) {
        e.preventDefault();
        if (!appState.token) {
            showMessage('请先登录后再提交定制订单');
            return;
        }
        if (!customState.selectedTemplate) {
            showMessage('请先选择定制模板');
            return;
        }

        const budgetRaw = (document.getElementById('custom-budget').value || '').trim();
        const budget = budgetRaw ? Number(budgetRaw) : null;
        const payload = {
            templateId: Number(document.getElementById('custom-template-id').value || customState.selectedTemplate.id),
            customTitle: (document.getElementById('custom-title').value || '').trim(),
            culturalIdea: (document.getElementById('custom-idea').value || '').trim(),
            culturalElements: (document.getElementById('custom-elements').value || '').trim(),
            assetDescription: (document.getElementById('custom-assets').value || '').trim(),
            colorScheme: (document.getElementById('custom-color').value || '').trim(),
            sizeNote: (document.getElementById('custom-size').value || '').trim(),
            budget: budget,
            quantity: Number(document.getElementById('custom-quantity').value || 1),
            receiverName: (document.getElementById('custom-receiver-name').value || '').trim(),
            receiverPhone: (document.getElementById('custom-receiver-phone').value || '').trim(),
            receiverAddress: (document.getElementById('custom-receiver-address').value || '').trim()
        };

        const aiPayload = resolveOrderAiPayload();
        if (aiPayload) {
            Object.assign(payload, aiPayload);
        }

        if (!payload.customTitle || !payload.culturalIdea || !payload.culturalElements || !payload.assetDescription
            || !payload.receiverName || !payload.receiverPhone || !payload.receiverAddress) {
            showMessage('请完整填写定制说明与收货信息');
            return;
        }
        if (payload.budget !== null && (!Number.isFinite(payload.budget) || payload.budget <= 0)) {
            showMessage('预算金额必须大于 0');
            return;
        }
        if (!Number.isFinite(payload.quantity) || payload.quantity <= 0 || payload.quantity > 20) {
            showMessage('定制数量需在 1 到 20 之间');
            return;
        }

        const submitBtn = document.getElementById('custom-submit-btn');
        setButtonLoading(submitBtn, true, '提交中...');
        try {
            const order = await apiRequest('/custom/orders', {
                method: 'POST',
                body: payload
            });
            showMessage(`定制订单已提交：${order.orderNo}`);
            form.reset();
            document.getElementById('custom-template-id').value = String(customState.selectedTemplate?.id || '');
            hydrateReceiverDefaults();
            updateTemplateSelectionViews(customState.selectedTemplate);
            renderTemplateInsightBoards(customState.selectedTemplate);
            clearCustomAiState();
            await loadMyCustomOrders();
            await switchCustomTab('custom-orders-tab');
        } catch (err) {
            showMessage(err.message || '提交定制订单失败');
        } finally {
            setButtonLoading(submitBtn, false);
        }
    });
}

function bindCustomOrderRefresh() {
    const refreshBtn = document.getElementById('custom-refresh-orders');
    if (!refreshBtn) return;
    refreshBtn.addEventListener('click', async function () {
        setButtonLoading(this, true, '刷新中...');
        try {
            await loadMyCustomOrders();
        } finally {
            setButtonLoading(this, false);
        }
    });
}

async function initCustomPage() {
    initBase();
    bindCustomTabs();
    bindCustomAiDraft();
    bindCustomAiImage();
    bindCustomAiSave();
    bindCustomOrderForm();
    bindCustomOrderRefresh();
    updateTemplateSelectionViews(null);
    renderTemplateInsightBoards(null);
    renderAiDraftResult(null);
    renderAiImageResult(null);
    renderAiSaveState();
    await loadKnowledgeForTemplate(null);
    hydrateReceiverDefaults();

    try {
        await loadCustomTemplates();
    } catch (e) {
        renderEmpty(document.getElementById('custom-template-grid'), e.message || '加载定制模板失败');
        renderEmpty(document.getElementById('custom-resource-summary'), e.message || '定制平台暂不可用');
        renderEmpty(document.getElementById('custom-knowledge-list'), e.message || '知识资源暂不可用');
        renderTemplateInsightBoards(null);
    }

    await loadMyCustomOrders();
    const savedTab = normalizeCustomTabId(sessionStorage.getItem(CUSTOM_ACTIVE_TAB_KEY));
    await switchCustomTab(savedTab);
}

document.addEventListener('DOMContentLoaded', initCustomPage);
