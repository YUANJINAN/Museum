(function () {
    const state = {
        authed: false,
        me: null,
        dashboard: null,
        users: [],
        knowledgeCategories: [],
        knowledgeItems: [],
        posts: [],
        activePostPreview: null,
        orders: [],
        customOrders: [],
        reports: [],
        chartResizeTimer: null,
        loadedSections: {
            dashboard: false,
            users: false,
            knowledge: false,
            posts: false,
            orders: false,
            customOrders: false,
            reports: false
        },
        paging: {
            users: { page: 1, pageSize: 20, total: 0, totalPages: 1 },
            items: { page: 1, pageSize: 20, total: 0, totalPages: 1 },
            posts: { page: 1, pageSize: 20, total: 0, totalPages: 1 },
            orders: { page: 1, pageSize: 20, total: 0, totalPages: 1 },
            customOrders: { page: 1, pageSize: 20, total: 0, totalPages: 1 },
            reports: { page: 1, pageSize: 20, total: 0, totalPages: 1 }
        }
    };

    function setAdminTitle(title) {
        const titleEl = document.getElementById('admin-title');
        if (titleEl) titleEl.textContent = title;
    }

    function setUserMeta(user) {
        const meta = document.getElementById('admin-user-meta');
        if (!meta) return;
        if (!user) {
            meta.textContent = '';
            return;
        }
        const name = user.displayName || user.username || '管理员';
        const role = (user.role || 'USER').toUpperCase();
        meta.textContent = `当前账号：${name} (${role})`;
    }

    function renderAdminStatusCard() {
        const statusEl = document.getElementById('user-status');
        if (!statusEl) return;
        const user = state.me || appState.user || null;
        if (state.authed && user) {
            const name = escapeHtml(user.displayName || user.username || '管理员');
            statusEl.classList.add('online');
            statusEl.innerHTML = `
                <button type="button" class="user-status-card admin-status-card" id="admin-status-trigger">
                    <span class="user-status-head">
                        <span class="user-status-avatar admin-status-avatar">管</span>
                        <span class="user-status-copy">
                            <strong class="user-status-title">${name}</strong>
                            <span class="user-status-meta">管理员已登录，点击返回仪表盘</span>
                        </span>
                    </span>
                    <span class="user-status-foot">
                        <span class="user-status-tag">后台在线</span>
                        <span class="user-status-action">查看工作台</span>
                    </span>
                </button>
            `;
            return;
        }
        statusEl.classList.remove('online');
        statusEl.innerHTML = `
            <button type="button" class="user-status-card admin-status-card admin-status-card-login" id="admin-status-trigger">
                <span class="user-status-head">
                    <span class="user-status-avatar admin-status-avatar">登</span>
                    <span class="user-status-copy">
                        <strong class="user-status-title">后台未登录</strong>
                        <span class="user-status-meta">点击进入管理员登录，不跳转前台账户页</span>
                    </span>
                </span>
                <span class="user-status-foot">
                    <span class="user-status-tag">管理员入口</span>
                    <span class="user-status-action">立即登录</span>
                </span>
            </button>
        `;
    }

    function bindAdminStatusCard() {
        const statusEl = document.getElementById('user-status');
        if (!statusEl || statusEl.dataset.adminBound === 'true') return;
        statusEl.dataset.adminBound = 'true';
        statusEl.addEventListener('click', async function (e) {
            const trigger = e.target.closest('#admin-status-trigger');
            if (!trigger) return;
            if (!state.authed) {
                showLogin('');
                const usernameInput = document.getElementById('admin-username');
                if (usernameInput) usernameInput.focus();
                return;
            }
            showAdminLayout();
            setUserMeta(state.me);
            switchSection('dashboard-section');
            try {
                await ensureSectionData('dashboard-section', false);
                updateLastSyncTime();
            } catch (err) {
                showMessage(err.message || '加载仪表盘失败');
            }
            const content = document.querySelector('.admin-content');
            if (content) content.scrollTo({ top: 0, behavior: 'smooth' });
        });
    }

    function showLogin(errorMsg) {
        const loginPanel = document.getElementById('admin-login-panel');
        const layout = document.getElementById('admin-layout');
        if (loginPanel) {
            loginPanel.hidden = false;
            loginPanel.style.display = 'flex';
        }
        if (layout) {
            layout.hidden = true;
            layout.style.display = 'none';
        }
        const err = document.getElementById('admin-login-error');
        if (err) err.textContent = errorMsg || '';
        renderAdminStatusCard();
    }

    function showAdminLayout() {
        const loginPanel = document.getElementById('admin-login-panel');
        const layout = document.getElementById('admin-layout');
        if (loginPanel) {
            loginPanel.hidden = true;
            loginPanel.style.display = 'none';
        }
        if (layout) {
            layout.hidden = false;
            layout.style.display = 'flex';
        }
        renderAdminStatusCard();
    }

    function setText(id, value) {
        const el = document.getElementById(id);
        if (!el) return;
        el.textContent = value == null ? '-' : String(value);
    }

    function updateLastSyncTime() {
        const el = document.getElementById('admin-last-sync');
        if (!el) return;
        el.textContent = new Date().toLocaleString();
    }

    function setCountTip(id, count) {
        const el = document.getElementById(id);
        if (!el) return;
        const total = Number.isFinite(Number(count)) ? Number(count) : 0;
        el.textContent = `${total} 条记录`;
    }

    function toPositiveInt(value, fallback) {
        const num = Number(value);
        if (!Number.isFinite(num) || num <= 0) return fallback;
        return Math.floor(num);
    }

    function parsePagedPayload(payload, page, pageSize) {
        const fallbackPage = toPositiveInt(page, 1);
        const fallbackPageSize = toPositiveInt(pageSize, 20);
        if (Array.isArray(payload)) {
            const total = payload.length;
            const totalPages = Math.max(1, Math.ceil(total / fallbackPageSize));
            return {
                items: payload,
                total,
                page: Math.min(fallbackPage, totalPages),
                pageSize: fallbackPageSize,
                totalPages
            };
        }
        const items = Array.isArray(payload?.items) ? payload.items : [];
        const total = Math.max(0, Number(payload?.total || items.length));
        const parsedPage = toPositiveInt(payload?.page, fallbackPage);
        const parsedPageSize = toPositiveInt(payload?.pageSize, fallbackPageSize);
        const totalPagesRaw = payload?.totalPages;
        const totalPages = Math.max(
            1,
            toPositiveInt(totalPagesRaw, Math.ceil(total / parsedPageSize) || 1)
        );
        const safePage = Math.min(parsedPage, totalPages);
        return { items, total, page: safePage, pageSize: parsedPageSize, totalPages };
    }

    function updatePagerUI(key) {
        const pager = state.paging[key];
        if (!pager) return;
        const info = document.getElementById(`admin-${key}-page-info`);
        const prev = document.getElementById(`admin-${key}-prev`);
        const next = document.getElementById(`admin-${key}-next`);
        if (info) {
            info.textContent = `第 ${pager.page} / ${pager.totalPages} 页（共 ${pager.total} 条）`;
        }
        if (prev) {
            prev.disabled = pager.page <= 1;
        }
        if (next) {
            next.disabled = pager.page >= pager.totalPages;
        }
    }

    function setPagerState(key, parsed) {
        if (!state.paging[key]) return;
        state.paging[key].page = parsed.page;
        state.paging[key].pageSize = parsed.pageSize;
        state.paging[key].total = parsed.total;
        state.paging[key].totalPages = parsed.totalPages;
        updatePagerUI(key);
    }

    function normalizeBadgeKey(value) {
        return String(value || '')
            .trim()
            .toLowerCase()
            .replace(/[^a-z0-9\u4e00-\u9fa5]+/g, '-')
            .replace(/(^-|-$)/g, '');
    }

    function renderBadge(text, key, prefix) {
        const normalized = normalizeBadgeKey(key || text || 'default');
        const base = prefix ? `${prefix}-${normalized}` : normalized;
        return `<span class="admin-badge ${base}">${escapeHtml(text || '-')}</span>`;
    }

    function renderRoleBadge(roleText) {
        const role = String(roleText || 'USER').toUpperCase();
        return renderBadge(role, role === 'ADMIN' ? 'admin' : 'user', 'role');
    }

    function renderUserStatusBadge(statusValue) {
        return statusValue === 1
            ? renderBadge('启用', 'enabled', 'status')
            : renderBadge('禁用', 'disabled', 'status');
    }

    function renderPostTypeBadge(typeValue) {
        const type = String(typeValue || '-').toLowerCase();
        return renderBadge(type || '-', type, 'type');
    }

    function renderOrderStatusBadge(statusValue) {
        const raw = String(statusValue || '-');
        const lower = raw.toLowerCase();
        let mapped = lower;
        if (lower.includes('paid') || lower.includes('支付') || lower.includes('完成')) mapped = 'paid';
        if (lower.includes('pending') || lower.includes('待') || lower.includes('处理')) mapped = 'pending';
        if (lower.includes('cancel') || lower.includes('失败') || lower.includes('关闭')) mapped = 'cancelled';
        return renderBadge(raw, mapped, 'order');
    }

    function getOrderPrimaryAction(statusValue) {
        const status = String(statusValue || '').trim().toUpperCase();
        if (status === 'CREATED') {
            return { label: '标记已支付', nextStatus: 'PAID', buttonClass: 'btn btn-secondary btn-mini' };
        }
        if (status === 'PAID') {
            return { label: '标记发货', nextStatus: 'SHIPPING', buttonClass: 'btn btn-secondary btn-mini' };
        }
        if (status === 'SHIPPING') {
            return { label: '标记完成', nextStatus: 'FINISHED', buttonClass: 'btn btn-primary btn-mini' };
        }
        return null;
    }

    function renderCustomOrderStatusBadge(statusValue) {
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
        const raw = String(statusValue || '').trim().toUpperCase();
        const text = map[raw] || raw || '-';
        let key = 'pending';
        if (raw === 'COMPLETED') key = 'paid';
        if (raw === 'CANCELLED') key = 'cancelled';
        if (raw === 'MATCHED' || raw === 'DESIGNING' || raw === 'PRODUCING' || raw === 'QUALITY_CHECK' || raw === 'SHIPPED') {
            key = 'paid';
        }
        return renderBadge(text, key, 'order');
    }

    function getCustomOrderPrimaryAction(statusValue) {
        const status = String(statusValue || '').trim().toUpperCase();
        if (status === 'MATCHED') {
            return { label: '进入设计', nextStatus: 'DESIGNING', buttonClass: 'btn btn-secondary btn-mini' };
        }
        if (status === 'DESIGNING') {
            return { label: '进入制作', nextStatus: 'PRODUCING', buttonClass: 'btn btn-secondary btn-mini' };
        }
        if (status === 'PRODUCING') {
            return { label: '进入质检', nextStatus: 'QUALITY_CHECK', buttonClass: 'btn btn-secondary btn-mini' };
        }
        if (status === 'QUALITY_CHECK') {
            return { label: '标记发货', nextStatus: 'SHIPPED', buttonClass: 'btn btn-secondary btn-mini' };
        }
        if (status === 'SHIPPED') {
            return { label: '标记完成', nextStatus: 'COMPLETED', buttonClass: 'btn btn-primary btn-mini' };
        }
        return null;
    }

    function renderReportTypeBadge(typeValue) {
        const raw = String(typeValue || '-');
        return renderBadge(raw, raw, 'report');
    }

    function parseDateValue(value) {
        if (!value) return null;
        const date = new Date(value);
        if (Number.isNaN(date.getTime())) return null;
        return date;
    }

    function setupCanvas(canvas) {
        if (!canvas) return null;
        const rect = canvas.getBoundingClientRect();
        const width = Math.max(320, Math.floor(rect.width || canvas.clientWidth || 320));
        const height = Math.max(220, Math.floor(rect.height || canvas.clientHeight || 220));
        const dpr = window.devicePixelRatio || 1;
        canvas.width = Math.floor(width * dpr);
        canvas.height = Math.floor(height * dpr);
        const ctx = canvas.getContext('2d');
        if (!ctx) return null;
        ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
        ctx.clearRect(0, 0, width, height);
        return { ctx, width, height };
    }

    function drawEmptyChart(canvasId, message) {
        const canvas = document.getElementById(canvasId);
        const setup = setupCanvas(canvas);
        if (!setup) return;
        const { ctx, width, height } = setup;
        ctx.fillStyle = 'rgba(0, 0, 0, 0.04)';
        ctx.fillRect(0, 0, width, height);
        ctx.fillStyle = '#7a7a7a';
        ctx.font = '13px Microsoft YaHei, sans-serif';
        ctx.textAlign = 'center';
        ctx.fillText(message || '暂无数据', width / 2, height / 2);
    }

    function buildMonthlyTrend(monthCount) {
        const monthlyTrend = state.dashboard && Array.isArray(state.dashboard.monthlyTrend)
            ? state.dashboard.monthlyTrend
            : [];
        if (monthlyTrend.length > 0) {
            const rows = monthlyTrend.slice(-Math.max(1, monthCount));
            return {
                labels: rows.map(item => item.monthLabel || item.monthKey || ''),
                posts: rows.map(item => Number(item.newsCount || 0)),
                reports: rows.map(item => Number(item.reportCount || 0))
            };
        }

        const sourceDates = []
            .concat((state.posts || []).map(item => parseDateValue(item.createdAt)))
            .concat((state.reports || []).map(item => parseDateValue(item.createdAt)))
            .filter(Boolean);

        let baseDate = new Date();
        if (sourceDates.length > 0) {
            const maxTime = Math.max(...sourceDates.map(date => date.getTime()));
            const latest = new Date(maxTime);
            const diffDays = Math.floor((Date.now() - latest.getTime()) / 86400000);
            if (diffDays > 60) {
                baseDate = latest;
            }
        }

        const mapPosts = new Map();
        const mapReports = new Map();
        const labels = [];
        const keys = [];

        for (let i = monthCount - 1; i >= 0; i -= 1) {
            const d = new Date(baseDate.getFullYear(), baseDate.getMonth() - i, 1);
            const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
            keys.push(key);
            labels.push(`${String(d.getMonth() + 1)}月`);
            mapPosts.set(key, 0);
            mapReports.set(key, 0);
        }

        (state.posts || []).forEach(item => {
            const d = parseDateValue(item.createdAt);
            if (!d) return;
            const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
            if (mapPosts.has(key)) {
                mapPosts.set(key, mapPosts.get(key) + 1);
            }
        });

        (state.reports || []).forEach(item => {
            const d = parseDateValue(item.createdAt);
            if (!d) return;
            const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
            if (mapReports.has(key)) {
                mapReports.set(key, mapReports.get(key) + 1);
            }
        });

        return {
            labels,
            posts: keys.map(key => mapPosts.get(key) || 0),
            reports: keys.map(key => mapReports.get(key) || 0)
        };
    }

    function drawLineChart() {
        const canvas = document.getElementById('admin-line-chart');
        const setup = setupCanvas(canvas);
        if (!setup) return;
        const { ctx, width, height } = setup;

        const trend = buildMonthlyTrend(8);
        const maxValue = Math.max(...trend.posts, ...trend.reports, 0);
        if (maxValue <= 0) {
            drawEmptyChart('admin-line-chart', '暂无趋势数据');
            return;
        }

        const padding = { top: 20, right: 24, bottom: 34, left: 34 };
        const chartW = width - padding.left - padding.right;
        const chartH = height - padding.top - padding.bottom;
        const yMaxBase = Math.max(maxValue, 1);
        const magnitude = Math.pow(10, Math.floor(Math.log10(yMaxBase)));
        const normalized = yMaxBase / magnitude;
        const yMax = (normalized <= 1 ? 1 : normalized <= 2 ? 2 : normalized <= 5 ? 5 : 10) * magnitude;
        const stepCount = 4;

        ctx.strokeStyle = 'rgba(0, 68, 69, 0.14)';
        ctx.lineWidth = 1;
        for (let i = 0; i <= stepCount; i += 1) {
            const y = padding.top + (chartH * i) / stepCount;
            ctx.beginPath();
            ctx.moveTo(padding.left, y);
            ctx.lineTo(width - padding.right, y);
            ctx.stroke();
        }

        ctx.fillStyle = '#6b7280';
        ctx.font = '11px Microsoft YaHei, sans-serif';
        ctx.textAlign = 'right';
        for (let i = 0; i <= stepCount; i += 1) {
            const value = Math.round(yMax - (yMax * i) / stepCount);
            const y = padding.top + (chartH * i) / stepCount + 4;
            ctx.fillText(String(value), padding.left - 6, y);
        }

        const toX = index => {
            if (trend.labels.length === 1) return padding.left + chartW / 2;
            return padding.left + (chartW * index) / (trend.labels.length - 1);
        };
        const toY = value => padding.top + chartH - (chartH * value) / yMax;

        ctx.textAlign = 'center';
        trend.labels.forEach((label, idx) => {
            ctx.fillStyle = '#6b7280';
            ctx.fillText(label, toX(idx), height - 12);
        });

        function drawSeries(values, color) {
            ctx.strokeStyle = color;
            ctx.fillStyle = color;
            ctx.lineWidth = 2;
            ctx.beginPath();
            values.forEach((v, idx) => {
                const x = toX(idx);
                const y = toY(v);
                if (idx === 0) ctx.moveTo(x, y);
                else ctx.lineTo(x, y);
            });
            ctx.stroke();

            values.forEach((v, idx) => {
                const x = toX(idx);
                const y = toY(v);
                ctx.beginPath();
                ctx.arc(x, y, 3, 0, Math.PI * 2);
                ctx.fill();
            });
        }

        drawSeries(trend.posts, '#2c786c');
        drawSeries(trend.reports, '#f59e0b');
    }

    function renderPieLegend(items, total) {
        const legend = document.getElementById('admin-pie-legend');
        if (!legend) return;
        if (!items || items.length === 0 || total <= 0) {
            legend.innerHTML = '<span>暂无占比数据</span>';
            return;
        }
        legend.innerHTML = items.map(item => {
            const percent = ((item.value / total) * 100).toFixed(1);
            return `<span><i class="chart-dot" style="background:${item.color}"></i>${escapeHtml(item.label)} ${percent}% (${item.value})</span>`;
        }).join('');
    }

    function drawPieChart() {
        const canvas = document.getElementById('admin-pie-chart');
        const setup = setupCanvas(canvas);
        if (!setup) return;
        const { ctx, width, height } = setup;
        const payload = state.dashboard || {};
        const items = [
            { label: '用户', value: Number(payload.userCount || 0), color: '#2c786c' },
            { label: '知识', value: Number(payload.knowledgeItemCount || 0), color: '#0ea5e9' },
            { label: '资讯', value: Number(payload.newsPostCount || 0), color: '#f59e0b' },
            { label: '商品', value: Number(payload.productCount || 0), color: '#8b5cf6' },
            { label: '订单', value: Number(payload.orderCount || 0), color: '#ef4444' },
            { label: '报告', value: Number(payload.reportCount || 0), color: '#64748b' }
        ].filter(item => item.value > 0);
        const total = items.reduce((sum, item) => sum + item.value, 0);

        renderPieLegend(items, total);
        if (total <= 0) {
            drawEmptyChart('admin-pie-chart', '暂无占比数据');
            return;
        }

        const cx = width / 2;
        const cy = height / 2;
        const radius = Math.min(width, height) * 0.34;
        const innerRadius = radius * 0.58;
        let start = -Math.PI / 2;

        items.forEach(item => {
            const angle = (item.value / total) * Math.PI * 2;
            ctx.beginPath();
            ctx.moveTo(cx, cy);
            ctx.arc(cx, cy, radius, start, start + angle);
            ctx.closePath();
            ctx.fillStyle = item.color;
            ctx.fill();
            start += angle;
        });

        ctx.beginPath();
        ctx.arc(cx, cy, innerRadius, 0, Math.PI * 2);
        ctx.fillStyle = 'rgba(255, 255, 255, 0.9)';
        ctx.fill();

        ctx.fillStyle = '#6b7280';
        ctx.textAlign = 'center';
        ctx.font = '12px Microsoft YaHei, sans-serif';
        ctx.fillText('总量', cx, cy - 6);
        ctx.fillStyle = '#004445';
        ctx.font = 'bold 18px Microsoft YaHei, sans-serif';
        ctx.fillText(String(total), cx, cy + 18);
    }

    function renderDashboardCharts() {
        if (!document.getElementById('dashboard-section')?.classList.contains('active')) {
            return;
        }
        drawLineChart();
        drawPieChart();
    }

    function scheduleDashboardChartRender() {
        if (state.chartResizeTimer) {
            clearTimeout(state.chartResizeTimer);
        }
        state.chartResizeTimer = setTimeout(renderDashboardCharts, 120);
    }

    function renderTableRows(tbodyId, rowsHtml, colSpan) {
        const tbody = document.getElementById(tbodyId);
        if (!tbody) return;
        const span = colSpan || 4;
        tbody.innerHTML = rowsHtml && rowsHtml.length > 0
            ? rowsHtml
            : `<tr><td colspan="${span}" class="admin-empty">暂无数据</td></tr>`;
    }

    function truncateText(value, limit) {
        const text = String(value || '');
        const max = Number.isFinite(Number(limit)) ? Number(limit) : 60;
        if (text.length <= max) return text;
        return text.slice(0, max) + '...';
    }

    function getPostTypeText(typeValue) {
        const type = String(typeValue || '').toLowerCase();
        if (type === 'recommend') return '宋潮美学线下活动资讯';
        if (type === 'latest') return '宋韵四艺小知识';
        return typeValue || '-';
    }

    function renderPostTags(tagsValue) {
        return String(tagsValue || '')
            .split(/[，,]/)
            .map(tag => tag.trim())
            .filter(Boolean)
            .map(tag => `<span class="admin-post-tag">${escapeHtml(tag)}</span>`)
            .join('');
    }

    function renderPostPreview(post) {
        const container = document.getElementById('admin-post-preview');
        if (!container) return;
        if (!post) {
            container.innerHTML = '<div class="admin-post-preview-empty">从下方列表中选择一条资讯，或先新增一条资讯，即可在这里查看详情预览。</div>';
            return;
        }
        const tags = renderPostTags(post.tags);
        const meta = [
            { label: '作者', value: post.authorName || '-' },
            { label: '分类', value: getPostTypeText(post.type) },
            { label: '发布时间', value: formatDate(post.createdAt) || '-' },
            { label: '更新时间', value: formatDate(post.updatedAt) || '-' }
        ];
        const metrics = [
            { label: '点赞', value: Number(post.likeCount || 0) },
            { label: '评论', value: Number(post.commentCount || 0) },
            { label: '收藏', value: Number(post.favoriteCount || 0) }
        ];
        container.innerHTML = `
            <div class="admin-post-preview-kicker">资讯预览</div>
            <h4 class="admin-post-preview-title">${escapeHtml(post.title || '-')}</h4>
            <div class="admin-post-preview-meta">
                ${meta.map(item => `
                    <span class="admin-post-meta-chip">
                        <strong>${escapeHtml(item.label)}</strong>
                        <span>${escapeHtml(item.value)}</span>
                    </span>
                `).join('')}
            </div>
            <div class="admin-post-preview-badges">
                ${renderPostTypeBadge(post.type || '-')}
                ${tags || '<span class="admin-post-tag admin-post-tag-muted">暂无标签</span>'}
            </div>
            <div class="admin-post-preview-content">${escapeHtml(post.content || '暂无内容')}</div>
            <div class="admin-post-preview-stats">
                ${metrics.map(item => `
                    <div class="admin-post-stat">
                        <strong>${item.value}</strong>
                        <span>${escapeHtml(item.label)}</span>
                    </div>
                `).join('')}
            </div>
        `;
    }

    function openPostModal(post) {
        const modal = document.getElementById('adminPostModal');
        if (!modal) return;
        if (post) {
            fillPostForm(post);
        } else {
            resetPostForm();
        }
        modal.classList.add('active');
        document.body.style.overflow = 'hidden';
        const titleInput = document.getElementById('admin-post-title');
        window.setTimeout(() => titleInput?.focus(), 60);
    }

    function closePostModal() {
        const modal = document.getElementById('adminPostModal');
        if (!modal) return;
        modal.classList.remove('active');
        document.body.style.overflow = '';
        resetPostForm();
    }

    function updateKnowledgeCategorySelectors() {
        const categories = state.knowledgeCategories || [];
        const filterSelect = document.getElementById('admin-item-category-filter');
        const formSelect = document.getElementById('admin-item-category');
        const filterValue = filterSelect ? filterSelect.value : '';
        const formValue = formSelect ? formSelect.value : '';

        if (filterSelect) {
            const options = ['<option value="">全部分类</option>']
                .concat(categories.map(cat => `<option value="${escapeHtml(cat.code || '')}">${escapeHtml(cat.name || '-')}</option>`));
            filterSelect.innerHTML = options.join('');
            if (categories.some(cat => String(cat.code || '') === filterValue)) {
                filterSelect.value = filterValue;
            }
        }

        if (formSelect) {
            const options = ['<option value="">选择分类</option>']
                .concat(categories.map(cat => `<option value="${cat.id}">${escapeHtml(cat.name || '-')}</option>`));
            formSelect.innerHTML = options.join('');
            if (categories.some(cat => String(cat.id) === String(formValue))) {
                formSelect.value = formValue;
            }
        }
    }

    function resetCategoryForm() {
        const form = document.getElementById('admin-category-form');
        if (form) form.reset();
        const idInput = document.getElementById('admin-category-id');
        if (idInput) idInput.value = '';
        const sortInput = document.getElementById('admin-category-sort');
        if (sortInput && !sortInput.value) sortInput.value = '0';
        const submitBtn = document.getElementById('admin-category-submit');
        if (submitBtn) submitBtn.textContent = '新增分类';
        const cancelBtn = document.getElementById('admin-category-cancel');
        if (cancelBtn) cancelBtn.hidden = true;
    }

    function fillCategoryForm(category) {
        if (!category) return;
        const idInput = document.getElementById('admin-category-id');
        const codeInput = document.getElementById('admin-category-code');
        const nameInput = document.getElementById('admin-category-name');
        const sortInput = document.getElementById('admin-category-sort');
        if (idInput) idInput.value = category.id || '';
        if (codeInput) codeInput.value = category.code || '';
        if (nameInput) nameInput.value = category.name || '';
        if (sortInput) sortInput.value = category.sortOrder == null ? '0' : String(category.sortOrder);
        const submitBtn = document.getElementById('admin-category-submit');
        if (submitBtn) submitBtn.textContent = '更新分类';
        const cancelBtn = document.getElementById('admin-category-cancel');
        if (cancelBtn) cancelBtn.hidden = false;
    }

    function resetItemForm() {
        const form = document.getElementById('admin-item-form');
        if (form) form.reset();
        const idInput = document.getElementById('admin-item-id');
        if (idInput) idInput.value = '';
        const submitBtn = document.getElementById('admin-item-submit');
        if (submitBtn) submitBtn.textContent = '新增条目';
        const cancelBtn = document.getElementById('admin-item-cancel');
        if (cancelBtn) cancelBtn.hidden = true;
        updateKnowledgeCategorySelectors();
    }

    function fillItemForm(item) {
        if (!item) return;
        const idInput = document.getElementById('admin-item-id');
        const categoryInput = document.getElementById('admin-item-category');
        const titleInput = document.getElementById('admin-item-title');
        const imageInput = document.getElementById('admin-item-image-url');
        const descInput = document.getElementById('admin-item-description');
        if (idInput) idInput.value = item.id || '';
        if (categoryInput) categoryInput.value = item.categoryId == null ? '' : String(item.categoryId);
        if (titleInput) titleInput.value = item.title || '';
        if (imageInput) imageInput.value = item.imageUrl || '';
        if (descInput) descInput.value = item.description || '';
        const submitBtn = document.getElementById('admin-item-submit');
        if (submitBtn) submitBtn.textContent = '更新条目';
        const cancelBtn = document.getElementById('admin-item-cancel');
        if (cancelBtn) cancelBtn.hidden = false;
    }

    function resetPostForm() {
        const form = document.getElementById('admin-post-form');
        if (form) form.reset();
        const idInput = document.getElementById('admin-post-id');
        if (idInput) idInput.value = '';
        const typeInput = document.getElementById('admin-post-form-type');
        if (typeInput && !typeInput.value) typeInput.value = 'latest';
        const submitBtn = document.getElementById('admin-post-submit');
        if (submitBtn) submitBtn.textContent = '新增资讯';
        const cancelBtn = document.getElementById('admin-post-cancel');
        if (cancelBtn) cancelBtn.hidden = false;
        const tip = document.getElementById('admin-post-form-tip');
        if (tip) tip.textContent = '在弹窗内完成资讯标题、分类、标签和正文编辑。';
        const modalTitle = document.getElementById('admin-post-modal-title');
        if (modalTitle) modalTitle.textContent = '新增资讯';
    }

    function fillPostForm(post) {
        if (!post) return;
        const idInput = document.getElementById('admin-post-id');
        const typeInput = document.getElementById('admin-post-form-type');
        const titleInput = document.getElementById('admin-post-title');
        const tagsInput = document.getElementById('admin-post-tags');
        const contentInput = document.getElementById('admin-post-content');
        if (idInput) idInput.value = post.id || '';
        if (typeInput) typeInput.value = post.type || 'latest';
        if (titleInput) titleInput.value = post.title || '';
        if (tagsInput) tagsInput.value = post.tags || '';
        if (contentInput) contentInput.value = post.content || '';
        const submitBtn = document.getElementById('admin-post-submit');
        if (submitBtn) submitBtn.textContent = '更新资讯';
        const cancelBtn = document.getElementById('admin-post-cancel');
        if (cancelBtn) cancelBtn.hidden = false;
        const tip = document.getElementById('admin-post-form-tip');
        if (tip) tip.textContent = `当前正在编辑资讯 #${post.id || '-'}，保存后会直接覆盖原内容。`;
        const modalTitle = document.getElementById('admin-post-modal-title');
        if (modalTitle) modalTitle.textContent = '编辑资讯';
    }

    function switchSection(targetId) {
        document.querySelectorAll('.admin-menu-item').forEach(btn => {
            btn.classList.toggle('active', btn.dataset.target === targetId);
        });
        document.querySelectorAll('.admin-section').forEach(section => {
            section.classList.toggle('active', section.id === targetId);
        });
        const map = {
            'dashboard-section': '仪表盘',
            'users-section': '用户管理',
            'knowledge-section': '知识库管理',
            'posts-section': '资讯管理',
            'orders-section': '订单管理',
            'custom-orders-section': '定制派单',
            'reports-section': '报告管理'
        };
        setAdminTitle(map[targetId] || '管理员中心');
    }

    function getSectionLoadKey(targetId) {
        const map = {
            'dashboard-section': 'dashboard',
            'users-section': 'users',
            'knowledge-section': 'knowledge',
            'posts-section': 'posts',
            'orders-section': 'orders',
            'custom-orders-section': 'customOrders',
            'reports-section': 'reports'
        };
        return map[targetId] || '';
    }

    async function ensureSectionData(targetId, force) {
        const key = getSectionLoadKey(targetId);
        if (!key) return;
        if (!force && state.loadedSections[key]) return;
        if (targetId === 'dashboard-section') {
            await loadAdminDashboard();
        } else if (targetId === 'users-section') {
            await loadUsers();
        } else if (targetId === 'knowledge-section') {
            await Promise.all([loadKnowledgeCategories(), loadKnowledgeItems()]);
        } else if (targetId === 'posts-section') {
            await loadPosts();
        } else if (targetId === 'orders-section') {
            await loadOrders();
        } else if (targetId === 'custom-orders-section') {
            await loadCustomOrders();
        } else if (targetId === 'reports-section') {
            await loadReports();
        }
        state.loadedSections[key] = true;
        updateLastSyncTime();
        if (targetId === 'dashboard-section') {
            renderDashboardCharts();
        }
    }

    function renderDashboard(data) {
        const payload = data || {};
        state.dashboard = payload;
        setText('kpi-users', payload.userCount ?? 0);
        setText('kpi-knowledge', payload.knowledgeItemCount ?? 0);
        setText('kpi-news', payload.newsPostCount ?? 0);
        setText('kpi-products', payload.productCount ?? 0);
        setText('kpi-orders', payload.orderCount ?? 0);
        setText('kpi-reports', payload.reportCount ?? 0);
        setText('kpi-graph-nodes', payload.graphNodeCount ?? 0);
        setText('kpi-graph-edges', payload.graphEdgeCount ?? 0);

        const posts = payload.recentPosts || [];
        const postsHtml = posts.map(post => `
            <tr>
                <td>${escapeHtml(post.title || '')}</td>
                <td>${renderPostTypeBadge(post.type || '-')}</td>
                <td>${escapeHtml(post.authorName || '-')}</td>
                <td>${escapeHtml(formatDate(post.createdAt) || '-')}</td>
            </tr>
        `).join('');
        renderTableRows('admin-recent-posts', postsHtml, 4);

        const products = payload.lowStockProducts || [];
        const productsHtml = products.map(product => `
            <tr>
                <td>${escapeHtml(product.name || '')}</td>
                <td>${renderBadge(product.productType || '-', product.productType || '-', 'type')}</td>
                <td>${product.stock == null ? '-' : renderBadge(String(product.stock), Number(product.stock) <= 5 ? 'pending' : 'enabled', 'status')}</td>
                <td>${product.price == null ? '-' : `<span class="admin-price">¥${product.price}</span>`}</td>
            </tr>
        `).join('');
        renderTableRows('admin-low-stock', productsHtml, 4);

        const reports = payload.recentReports || [];
        const reportsHtml = reports.map(report => `
            <tr>
                <td>${renderReportTypeBadge(report.reportType || '-')}</td>
                <td>${escapeHtml(report.detail || '-')}</td>
                <td>${escapeHtml(report.contact || '-')}</td>
                <td>${escapeHtml(formatDate(report.createdAt) || '-')}</td>
            </tr>
        `).join('');
        renderTableRows('admin-recent-reports', reportsHtml, 4);
        scheduleDashboardChartRender();
    }

    async function loadAdminDashboard() {
        const data = await apiRequest('/admin/dashboard');
        renderDashboard(data);
        state.loadedSections.dashboard = true;
    }

    async function loadUsers() {
        const pager = state.paging.users;
        const keyword = (document.getElementById('admin-user-keyword')?.value || '').trim();
        const params = [
            `page=${pager.page}`,
            `pageSize=${pager.pageSize}`
        ];
        if (keyword) params.push(`keyword=${encodeURIComponent(keyword)}`);
        const payload = await apiRequest(`/admin/users?${params.join('&')}`);
        const parsed = parsePagedPayload(payload, pager.page, pager.pageSize);
        if (pager.page > parsed.totalPages) {
            pager.page = parsed.totalPages;
            return loadUsers();
        }
        setPagerState('users', parsed);
        state.users = parsed.items;
        setCountTip('admin-users-count-tip', parsed.total);
        const html = parsed.items.map(user => {
            const roleText = (user.role || 'USER').toUpperCase();
            const toggleStatusAction = user.status === 1 ? 'disable' : 'enable';
            const toggleStatusLabel = user.status === 1 ? '禁用' : '启用';
            const toggleRoleAction = roleText === 'ADMIN' ? 'set-user' : 'set-admin';
            const toggleRoleLabel = roleText === 'ADMIN' ? '设为普通用户' : '设为管理员';
            return `
                <tr>
                    <td>${user.id ?? '-'}</td>
                    <td>${escapeHtml(user.username || '-')}</td>
                    <td>${escapeHtml(user.displayName || '-')}</td>
                    <td>${renderRoleBadge(roleText)}</td>
                    <td>${renderUserStatusBadge(user.status)}</td>
                    <td>${escapeHtml(formatDate(user.createdAt) || '-')}</td>
                    <td>
                        <div class="admin-btn-row">
                            <button class="btn btn-secondary btn-mini admin-user-action" data-action="${toggleStatusAction}" data-id="${user.id}">${toggleStatusLabel}</button>
                            <button class="btn btn-secondary btn-mini admin-user-action" data-action="${toggleRoleAction}" data-id="${user.id}">${toggleRoleLabel}</button>
                        </div>
                    </td>
                </tr>
            `;
        }).join('');
        renderTableRows('admin-users-body', html, 7);
        state.loadedSections.users = true;
    }

    async function loadKnowledgeCategories() {
        const payload = await apiRequest('/admin/knowledge/categories');
        const categories = Array.isArray(payload) ? payload : [];
        state.knowledgeCategories = categories;
        updateKnowledgeCategorySelectors();
        const html = categories.map(category => `
            <tr>
                <td>${category.id ?? '-'}</td>
                <td>${escapeHtml(category.code || '-')}</td>
                <td>${escapeHtml(category.name || '-')}</td>
                <td>${category.sortOrder == null ? 0 : category.sortOrder}</td>
                <td>
                    <div class="admin-btn-row">
                        <button class="btn btn-secondary btn-mini admin-category-edit" data-id="${category.id}">编辑</button>
                        <button class="btn btn-danger btn-mini admin-category-delete" data-id="${category.id}">删除</button>
                    </div>
                </td>
            </tr>
        `).join('');
        renderTableRows('admin-categories-body', html, 5);
        state.loadedSections.knowledge = true;
    }

    async function loadKnowledgeItems() {
        const pager = state.paging.items;
        const categoryCode = (document.getElementById('admin-item-category-filter')?.value || '').trim();
        const keyword = (document.getElementById('admin-item-keyword')?.value || '').trim();
        const params = [
            `page=${pager.page}`,
            `pageSize=${pager.pageSize}`
        ];
        if (categoryCode) params.push(`categoryCode=${encodeURIComponent(categoryCode)}`);
        if (keyword) params.push(`keyword=${encodeURIComponent(keyword)}`);
        const payload = await apiRequest(`/admin/knowledge/items?${params.join('&')}`);
        const parsed = parsePagedPayload(payload, pager.page, pager.pageSize);
        if (pager.page > parsed.totalPages) {
            pager.page = parsed.totalPages;
            return loadKnowledgeItems();
        }
        setPagerState('items', parsed);
        state.knowledgeItems = parsed.items;
        setCountTip('admin-items-count-tip', parsed.total);
        const html = parsed.items.map(item => {
            const imageCell = item.imageUrl
                ? `<a href="${escapeHtml(item.imageUrl)}" target="_blank" rel="noopener">${escapeHtml(item.imageUrl)}</a>`
                : '-';
            return `
                <tr>
                    <td>${item.id ?? '-'}</td>
                    <td>${escapeHtml(item.title || '-')}</td>
                    <td>${escapeHtml(item.categoryName || '-')}</td>
                    <td>${imageCell}</td>
                    <td title="${escapeHtml(item.description || '')}">${escapeHtml(truncateText(item.description || '-', 60))}</td>
                    <td>${escapeHtml(formatDate(item.createdAt) || '-')}</td>
                    <td>
                        <div class="admin-btn-row">
                            <button class="btn btn-secondary btn-mini admin-item-edit" data-id="${item.id}">编辑</button>
                            <button class="btn btn-danger btn-mini admin-item-delete" data-id="${item.id}">删除</button>
                        </div>
                    </td>
                </tr>
            `;
        }).join('');
        renderTableRows('admin-items-body', html, 7);
        state.loadedSections.knowledge = true;
    }

    async function loadPosts() {
        const pager = state.paging.posts;
        const type = (document.getElementById('admin-post-type')?.value || '').trim();
        const keyword = (document.getElementById('admin-post-keyword')?.value || '').trim();
        const params = [
            `page=${pager.page}`,
            `pageSize=${pager.pageSize}`
        ];
        if (type) params.push(`type=${encodeURIComponent(type)}`);
        if (keyword) params.push(`keyword=${encodeURIComponent(keyword)}`);
        const payload = await apiRequest(`/admin/posts?${params.join('&')}`);
        const parsed = parsePagedPayload(payload, pager.page, pager.pageSize);
        if (pager.page > parsed.totalPages) {
            pager.page = parsed.totalPages;
            return loadPosts();
        }
        setPagerState('posts', parsed);
        state.posts = parsed.items;
        setCountTip('admin-posts-count-tip', parsed.total);
        const activePreviewId = state.activePostPreview && state.activePostPreview.id != null
            ? String(state.activePostPreview.id)
            : '';
        const html = parsed.items.map(post => `
            <tr class="admin-post-row${String(post.id) === activePreviewId ? ' active' : ''}">
                <td>${post.id ?? '-'}</td>
                <td>${escapeHtml(post.title || '-')}</td>
                <td>${renderPostTypeBadge(post.type || '-')}</td>
                <td>${escapeHtml(post.authorName || '-')}</td>
                <td>${escapeHtml(formatDate(post.createdAt) || '-')}</td>
                <td>
                    <div class="admin-btn-row">
                        <button class="btn btn-secondary btn-mini admin-post-preview-btn" data-id="${post.id}">预览</button>
                        <button class="btn btn-secondary btn-mini admin-post-edit" data-id="${post.id}">编辑</button>
                        <button class="btn btn-danger btn-mini admin-post-delete" data-id="${post.id}">删除</button>
                    </div>
                </td>
            </tr>
        `).join('');
        renderTableRows('admin-posts-body', html, 6);
        if (state.activePostPreview && state.activePostPreview.id != null) {
            const fresh = parsed.items.find(item => String(item.id) === String(state.activePostPreview.id));
            if (fresh) {
                state.activePostPreview = fresh;
            }
            renderPostPreview(state.activePostPreview);
        } else if (parsed.items.length > 0) {
            state.activePostPreview = parsed.items[0];
            renderPostPreview(parsed.items[0]);
        } else {
            state.activePostPreview = null;
            renderPostPreview(null);
        }
        state.loadedSections.posts = true;
    }

    async function loadOrders() {
        const pager = state.paging.orders;
        const payload = await apiRequest(`/admin/orders?page=${pager.page}&pageSize=${pager.pageSize}`);
        const parsed = parsePagedPayload(payload, pager.page, pager.pageSize);
        if (pager.page > parsed.totalPages) {
            pager.page = parsed.totalPages;
            return loadOrders();
        }
        setPagerState('orders', parsed);
        state.orders = parsed.items;
        setCountTip('admin-orders-count-tip', parsed.total);
        const html = parsed.items.map(order => {
            const primary = getOrderPrimaryAction(order.status);
            const currentStatus = String(order.status || '').toUpperCase();
            const canCancel = currentStatus !== 'FINISHED' && currentStatus !== 'CANCELLED';
            const actions = [];
            if (primary) {
                actions.push(
                    `<button class="${primary.buttonClass} admin-order-action" data-id="${order.id}" data-status="${primary.nextStatus}">${primary.label}</button>`
                );
            }
            if (canCancel) {
                actions.push(
                    '<button class="btn btn-danger btn-mini admin-order-action" data-id="' + order.id + '" data-status="CANCELLED">取消订单</button>'
                );
            }
            if (actions.length === 0) {
                actions.push('<span class="admin-toolbar-meta">无需操作</span>');
            }
            return `
                <tr>
                    <td>${escapeHtml(order.orderNo || '-')}</td>
                    <td>${escapeHtml(order.productName || '-')}</td>
                    <td>${order.quantity ?? '-'}</td>
                    <td>${order.price == null ? '-' : `<span class="admin-price">¥${order.price}</span>`}</td>
                    <td>${escapeHtml(order.receiverName || '-')}</td>
                    <td>${escapeHtml(order.receiverPhone || '-')}</td>
                    <td>${renderOrderStatusBadge(order.status || '-')}</td>
                    <td>${escapeHtml(formatDate(order.createdAt) || '-')}</td>
                    <td><div class="admin-btn-row">${actions.join('')}</div></td>
                </tr>
            `;
        }).join('');
        renderTableRows('admin-orders-body', html, 9);
        state.loadedSections.orders = true;
    }

    async function loadCustomOrders() {
        const pager = state.paging.customOrders;
        const status = (document.getElementById('admin-custom-order-status')?.value || '').trim();
        const params = [`page=${pager.page}`, `pageSize=${pager.pageSize}`];
        if (status) params.push(`status=${encodeURIComponent(status)}`);
        const payload = await apiRequest(`/admin/custom/orders?${params.join('&')}`);
        const parsed = parsePagedPayload(payload, pager.page, pager.pageSize);
        if (pager.page > parsed.totalPages) {
            pager.page = parsed.totalPages;
            return loadCustomOrders();
        }
        setPagerState('customOrders', parsed);
        state.customOrders = parsed.items;
        setCountTip('admin-custom-orders-count-tip', parsed.total);
        const html = parsed.items.map(order => {
            const primary = getCustomOrderPrimaryAction(order.status);
            const currentStatus = String(order.status || '').toUpperCase();
            const canRematch = currentStatus !== 'COMPLETED' && currentStatus !== 'CANCELLED';
            const canCancel = canRematch && currentStatus !== 'SHIPPED';
            const actions = [];
            if (primary) {
                actions.push(
                    `<button class="${primary.buttonClass} admin-custom-order-action" data-id="${order.id}" data-status="${primary.nextStatus}">${primary.label}</button>`
                );
            }
            if (canRematch) {
                actions.push(
                    `<button class="btn btn-secondary btn-mini admin-custom-order-rematch" data-id="${order.id}">重匹配工匠</button>`
                );
            }
            if (canCancel) {
                actions.push(
                    `<button class="btn btn-danger btn-mini admin-custom-order-action" data-id="${order.id}" data-status="CANCELLED">取消定制</button>`
                );
            }
            if (actions.length === 0) {
                actions.push('<span class="admin-toolbar-meta">无需操作</span>');
            }
            return `
                <tr>
                    <td>${escapeHtml(order.orderNo || '-')}</td>
                    <td>
                        <div>${escapeHtml(order.customTitle || '-')}</div>
                        <div class="admin-toolbar-meta">${escapeHtml(order.templateName || '-')}</div>
                    </td>
                    <td>${escapeHtml(order.categoryName || '-')}</td>
                    <td>${escapeHtml(order.inheritorName || '待匹配')}</td>
                    <td>${escapeHtml(order.artisanName || '待派工')}</td>
                    <td>${renderCustomOrderStatusBadge(order.status || '-')}</td>
                    <td>
                        <div>${escapeHtml(order.receiverName || '-')}</div>
                        <div class="admin-toolbar-meta">${escapeHtml(order.receiverPhone || '-')}</div>
                    </td>
                    <td>${escapeHtml(formatDate(order.createdAt) || '-')}</td>
                    <td><div class="admin-btn-row">${actions.join('')}</div></td>
                </tr>
            `;
        }).join('');
        renderTableRows('admin-custom-orders-body', html, 9);
        state.loadedSections.customOrders = true;
    }

    async function loadReports() {
        const pager = state.paging.reports;
        const payload = await apiRequest(`/admin/reports?page=${pager.page}&pageSize=${pager.pageSize}`);
        const parsed = parsePagedPayload(payload, pager.page, pager.pageSize);
        if (pager.page > parsed.totalPages) {
            pager.page = parsed.totalPages;
            return loadReports();
        }
        setPagerState('reports', parsed);
        state.reports = parsed.items;
        setCountTip('admin-reports-count-tip', parsed.total);
        const html = parsed.items.map(report => `
            <tr>
                <td>${report.id ?? '-'}</td>
                <td>${renderReportTypeBadge(report.reportType || '-')}</td>
                <td>${escapeHtml(report.detail || '-')}</td>
                <td>${escapeHtml(report.contact || '-')}</td>
                <td>${escapeHtml(formatDate(report.createdAt) || '-')}</td>
                <td>
                    <div class="admin-btn-row">
                        <button class="btn btn-danger btn-mini admin-report-delete" data-id="${report.id}">删除</button>
                    </div>
                </td>
            </tr>
        `).join('');
        renderTableRows('admin-reports-body', html, 6);
        state.loadedSections.reports = true;
    }

    async function loadAllAdminData() {
        await Promise.all([
            loadAdminDashboard(),
            loadUsers(),
            loadKnowledgeCategories(),
            loadKnowledgeItems(),
            loadPosts(),
            loadOrders(),
            loadReports()
        ]);
        try {
            await loadCustomOrders();
            state.loadedSections.customOrders = true;
        } catch (e) {
            state.loadedSections.customOrders = false;
        }
        state.loadedSections.dashboard = true;
        state.loadedSections.users = true;
        state.loadedSections.knowledge = true;
        state.loadedSections.posts = true;
        state.loadedSections.orders = true;
        state.loadedSections.reports = true;
        updateLastSyncTime();
        renderDashboardCharts();
    }

    async function updateUserStatus(userId, status) {
        await apiRequest(`/admin/users/${userId}/status`, {
            method: 'PATCH',
            body: { status }
        });
    }

    async function updateUserRole(userId, role) {
        await apiRequest(`/admin/users/${userId}/role`, {
            method: 'PATCH',
            body: { role }
        });
    }

    async function updateOrderStatus(orderId, status) {
        await apiRequest(`/admin/orders/${orderId}/status`, {
            method: 'PATCH',
            body: { status }
        });
    }

    async function updateCustomOrderStatus(orderId, status) {
        await apiRequest(`/admin/custom/orders/${orderId}/status`, {
            method: 'PATCH',
            body: { status }
        });
    }

    async function reassignCustomOrderArtisan(orderId) {
        await apiRequest(`/admin/custom/orders/${orderId}/assign`, {
            method: 'PATCH',
            body: {}
        });
    }

    async function deleteReport(reportId) {
        await apiRequest(`/admin/reports/${reportId}`, {
            method: 'DELETE'
        });
    }

    async function createKnowledgeCategory(payload) {
        await apiRequest('/admin/knowledge/categories', {
            method: 'POST',
            body: payload
        });
    }

    async function updateKnowledgeCategory(categoryId, payload) {
        await apiRequest(`/admin/knowledge/categories/${categoryId}`, {
            method: 'PUT',
            body: payload
        });
    }

    async function deleteKnowledgeCategory(categoryId) {
        await apiRequest(`/admin/knowledge/categories/${categoryId}`, {
            method: 'DELETE'
        });
    }

    async function createKnowledgeItem(payload) {
        await apiRequest('/admin/knowledge/items', {
            method: 'POST',
            body: payload
        });
    }

    async function updateKnowledgeItem(itemId, payload) {
        await apiRequest(`/admin/knowledge/items/${itemId}`, {
            method: 'PUT',
            body: payload
        });
    }

    async function deleteKnowledgeItem(itemId) {
        await apiRequest(`/admin/knowledge/items/${itemId}`, {
            method: 'DELETE'
        });
    }

    async function createAdminPost(payload) {
        return apiRequest('/admin/posts', {
            method: 'POST',
            body: payload
        });
    }

    async function updateAdminPost(postId, payload) {
        return apiRequest(`/admin/posts/${postId}`, {
            method: 'PUT',
            body: payload
        });
    }

    async function performAdminLogin(username, password) {
        const data = await apiRequest('/auth/login', {
            method: 'POST',
            body: { username, password }
        });
        const user = data?.user || null;
        const role = (user?.role || '').toUpperCase();
        if (role !== 'ADMIN') {
            if (data?.token) {
                setToken(data.token);
                try {
                    await apiRequest('/auth/logout', { method: 'POST' });
                } catch (e) {
                    // ignore
                }
            }
            setToken('');
            setUser(null);
            throw new Error('当前账号不是管理员');
        }
        setToken(data.token || '');
        setUser(user);
        state.me = user;
        state.authed = true;
    }

    async function verifyAdminSession() {
        if (!appState.token) {
            state.authed = false;
            state.me = null;
            return false;
        }
        try {
            const me = await apiRequest('/auth/me');
            const role = (me?.role || '').toUpperCase();
            if (role !== 'ADMIN') {
                state.authed = false;
                state.me = null;
                setToken('');
                setUser(null);
                return false;
            }
            setUser(me);
            state.authed = true;
            state.me = me;
            return true;
        } catch (e) {
            state.authed = false;
            state.me = null;
            setToken('');
            setUser(null);
            return false;
        }
    }

    async function doLogout() {
        try {
            if (appState.token) {
                await apiRequest('/auth/logout', { method: 'POST' });
            }
        } catch (e) {
            // ignore
        }
        setToken('');
        setUser(null);
        state.authed = false;
        state.me = null;
        state.dashboard = null;
        state.users = [];
        state.knowledgeCategories = [];
        state.knowledgeItems = [];
        state.posts = [];
        state.activePostPreview = null;
        state.orders = [];
        state.customOrders = [];
        state.reports = [];
        state.loadedSections = {
            dashboard: false,
            users: false,
            knowledge: false,
            posts: false,
            orders: false,
            customOrders: false,
            reports: false
        };
        state.paging.users = { page: 1, pageSize: 20, total: 0, totalPages: 1 };
        state.paging.items = { page: 1, pageSize: 20, total: 0, totalPages: 1 };
        state.paging.posts = { page: 1, pageSize: 20, total: 0, totalPages: 1 };
        state.paging.orders = { page: 1, pageSize: 20, total: 0, totalPages: 1 };
        state.paging.customOrders = { page: 1, pageSize: 20, total: 0, totalPages: 1 };
        state.paging.reports = { page: 1, pageSize: 20, total: 0, totalPages: 1 };
        resetPostForm();
        renderPostPreview(null);
        showLogin('');
    }

    function bindMenu() {
        document.getElementById('admin-menu')?.addEventListener('click', async function (e) {
            const btn = e.target.closest('.admin-menu-item');
            if (!btn) return;
            const targetId = btn.dataset.target;
            if (!targetId) return;
            switchSection(targetId);
            try {
                await ensureSectionData(targetId, false);
            } catch (err) {
                showMessage(err.message || '加载模块失败');
            }
        });
    }

    function bindEnterToClick(inputId, buttonId) {
        const input = document.getElementById(inputId);
        const button = document.getElementById(buttonId);
        if (!input || !button) return;
        input.addEventListener('keydown', function (e) {
            if (e.key !== 'Enter') return;
            e.preventDefault();
            button.click();
        });
    }

    function bindActions() {
        bindEnterToClick('admin-user-keyword', 'admin-user-search');
        bindEnterToClick('admin-item-keyword', 'admin-item-search');
        bindEnterToClick('admin-post-keyword', 'admin-post-search');

        document.getElementById('admin-refresh-all')?.addEventListener('click', async function () {
            try {
                setButtonLoading(this, true, '刷新中...');
                await loadAllAdminData();
            } catch (e) {
                showMessage(e.message || '刷新失败');
            } finally {
                setButtonLoading(this, false);
            }
        });

        document.getElementById('admin-user-search')?.addEventListener('click', async function () {
            state.paging.users.page = 1;
            try {
                setButtonLoading(this, true, '搜索中...');
                await loadUsers();
                updateLastSyncTime();
            } catch (e) {
                showMessage(e.message || '加载用户失败');
            } finally {
                setButtonLoading(this, false);
            }
        });
        document.getElementById('admin-user-refresh')?.addEventListener('click', async function () {
            try {
                setButtonLoading(this, true, '刷新中...');
                await loadUsers();
                updateLastSyncTime();
            } catch (e) {
                showMessage(e.message || '加载用户失败');
            } finally {
                setButtonLoading(this, false);
            }
        });

        document.getElementById('admin-item-search')?.addEventListener('click', async function () {
            state.paging.items.page = 1;
            try {
                setButtonLoading(this, true, '搜索中...');
                await loadKnowledgeItems();
                updateLastSyncTime();
            } catch (e) {
                showMessage(e.message || '加载知识条目失败');
            } finally {
                setButtonLoading(this, false);
            }
        });
        document.getElementById('admin-item-refresh')?.addEventListener('click', async function () {
            try {
                setButtonLoading(this, true, '刷新中...');
                await Promise.all([loadKnowledgeCategories(), loadKnowledgeItems()]);
                updateLastSyncTime();
            } catch (e) {
                showMessage(e.message || '加载知识库失败');
            } finally {
                setButtonLoading(this, false);
            }
        });
        document.getElementById('admin-item-category-filter')?.addEventListener('change', async function () {
            state.paging.items.page = 1;
            try { await loadKnowledgeItems(); updateLastSyncTime(); } catch (e) { showMessage(e.message || '加载知识条目失败'); }
        });

        document.getElementById('admin-category-form')?.addEventListener('submit', async function (e) {
            e.preventDefault();
            const id = (document.getElementById('admin-category-id')?.value || '').trim();
            const code = (document.getElementById('admin-category-code')?.value || '').trim();
            const name = (document.getElementById('admin-category-name')?.value || '').trim();
            const sortOrderInput = (document.getElementById('admin-category-sort')?.value || '').trim();
            const sortOrder = Number.isFinite(Number(sortOrderInput)) ? Number(sortOrderInput) : 0;

            if (!code || !name) {
                showMessage('请填写分类编码和分类名称');
                return;
            }

            const payload = { code, name, sortOrder };
            const submitBtn = document.getElementById('admin-category-submit');
            if (submitBtn) submitBtn.disabled = true;
            try {
                if (id) {
                    await updateKnowledgeCategory(id, payload);
                } else {
                    await createKnowledgeCategory(payload);
                }
                resetCategoryForm();
                state.paging.items.page = 1;
                await Promise.all([loadKnowledgeCategories(), loadKnowledgeItems(), loadAdminDashboard()]);
                updateLastSyncTime();
                showMessage(id ? '分类已更新' : '分类已新增');
            } catch (err) {
                showMessage(err.message || '分类保存失败');
            } finally {
                if (submitBtn) submitBtn.disabled = false;
            }
        });

        document.getElementById('admin-category-cancel')?.addEventListener('click', function () {
            resetCategoryForm();
        });

        document.getElementById('admin-item-form')?.addEventListener('submit', async function (e) {
            e.preventDefault();
            const id = (document.getElementById('admin-item-id')?.value || '').trim();
            const categoryIdRaw = (document.getElementById('admin-item-category')?.value || '').trim();
            const title = (document.getElementById('admin-item-title')?.value || '').trim();
            const imageUrl = (document.getElementById('admin-item-image-url')?.value || '').trim();
            const description = (document.getElementById('admin-item-description')?.value || '').trim();
            const categoryId = Number(categoryIdRaw);

            if (!Number.isFinite(categoryId) || categoryId <= 0) {
                showMessage('请选择分类');
                return;
            }
            if (!title) {
                showMessage('请填写条目标题');
                return;
            }

            const payload = {
                categoryId,
                title,
                imageUrl: imageUrl || null,
                description: description || null
            };
            const submitBtn = document.getElementById('admin-item-submit');
            if (submitBtn) submitBtn.disabled = true;
            try {
                if (id) {
                    await updateKnowledgeItem(id, payload);
                } else {
                    await createKnowledgeItem(payload);
                }
                resetItemForm();
                state.paging.items.page = 1;
                await Promise.all([loadKnowledgeItems(), loadAdminDashboard()]);
                updateLastSyncTime();
                showMessage(id ? '条目已更新' : '条目已新增');
            } catch (err) {
                showMessage(err.message || '条目保存失败');
            } finally {
                if (submitBtn) submitBtn.disabled = false;
            }
        });

        document.getElementById('admin-item-cancel')?.addEventListener('click', function () {
            resetItemForm();
        });

        document.getElementById('admin-post-create')?.addEventListener('click', function () {
            openPostModal(null);
        });

        document.getElementById('admin-post-form')?.addEventListener('submit', async function (e) {
            e.preventDefault();
            const id = (document.getElementById('admin-post-id')?.value || '').trim();
            const title = (document.getElementById('admin-post-title')?.value || '').trim();
            const content = (document.getElementById('admin-post-content')?.value || '').trim();
            const tags = (document.getElementById('admin-post-tags')?.value || '').trim();
            const type = (document.getElementById('admin-post-form-type')?.value || 'latest').trim();

            if (!title || !content) {
                showMessage('请填写资讯标题和内容');
                return;
            }

            const payload = { title, content, tags, type };
            const submitBtn = document.getElementById('admin-post-submit');
            if (submitBtn) submitBtn.disabled = true;
            try {
                const post = id
                    ? await updateAdminPost(id, payload)
                    : await createAdminPost(payload);
                state.activePostPreview = post || state.activePostPreview;
                await Promise.all([loadPosts(), loadAdminDashboard()]);
                updateLastSyncTime();
                closePostModal();
                if (id) {
                    showMessage('资讯已更新');
                } else {
                    showMessage('资讯已新增');
                }
            } catch (err) {
                showMessage(err.message || (id ? '资讯更新失败' : '资讯新增失败'));
            } finally {
                if (submitBtn) submitBtn.disabled = false;
            }
        });

        document.getElementById('admin-post-cancel')?.addEventListener('click', function () {
            closePostModal();
        });
        document.getElementById('admin-post-modal-close')?.addEventListener('click', function () {
            closePostModal();
        });
        document.getElementById('adminPostModal')?.addEventListener('click', function (e) {
            if (e.target === this) {
                closePostModal();
            }
        });
        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape' && document.getElementById('adminPostModal')?.classList.contains('active')) {
                closePostModal();
            }
        });

        document.getElementById('admin-post-search')?.addEventListener('click', async function () {
            state.paging.posts.page = 1;
            try {
                setButtonLoading(this, true, '搜索中...');
                await loadPosts();
                updateLastSyncTime();
            } catch (e) {
                showMessage(e.message || '加载资讯失败');
            } finally {
                setButtonLoading(this, false);
            }
        });
        document.getElementById('admin-post-refresh')?.addEventListener('click', async function () {
            try {
                setButtonLoading(this, true, '刷新中...');
                await loadPosts();
                updateLastSyncTime();
            } catch (e) {
                showMessage(e.message || '加载资讯失败');
            } finally {
                setButtonLoading(this, false);
            }
        });

        document.getElementById('admin-order-refresh')?.addEventListener('click', async function () {
            try {
                setButtonLoading(this, true, '刷新中...');
                await loadOrders();
                updateLastSyncTime();
            } catch (e) {
                showMessage(e.message || '加载订单失败');
            } finally {
                setButtonLoading(this, false);
            }
        });
        document.getElementById('admin-custom-order-search')?.addEventListener('click', async function () {
            state.paging.customOrders.page = 1;
            try {
                setButtonLoading(this, true, '筛选中...');
                await loadCustomOrders();
                updateLastSyncTime();
            } catch (e) {
                showMessage(e.message || '加载定制订单失败');
            } finally {
                setButtonLoading(this, false);
            }
        });
        document.getElementById('admin-custom-order-refresh')?.addEventListener('click', async function () {
            try {
                setButtonLoading(this, true, '刷新中...');
                await loadCustomOrders();
                updateLastSyncTime();
            } catch (e) {
                showMessage(e.message || '加载定制订单失败');
            } finally {
                setButtonLoading(this, false);
            }
        });
        document.getElementById('admin-report-refresh')?.addEventListener('click', async function () {
            try {
                setButtonLoading(this, true, '刷新中...');
                await loadReports();
                updateLastSyncTime();
            } catch (e) {
                showMessage(e.message || '加载报告失败');
            } finally {
                setButtonLoading(this, false);
            }
        });

        document.getElementById('admin-users-prev')?.addEventListener('click', async function () {
            if (state.paging.users.page <= 1) return;
            state.paging.users.page -= 1;
            try { await loadUsers(); updateLastSyncTime(); } catch (e) { showMessage(e.message || '加载用户失败'); }
        });
        document.getElementById('admin-users-next')?.addEventListener('click', async function () {
            if (state.paging.users.page >= state.paging.users.totalPages) return;
            state.paging.users.page += 1;
            try { await loadUsers(); updateLastSyncTime(); } catch (e) { showMessage(e.message || '加载用户失败'); }
        });

        document.getElementById('admin-items-prev')?.addEventListener('click', async function () {
            if (state.paging.items.page <= 1) return;
            state.paging.items.page -= 1;
            try { await loadKnowledgeItems(); updateLastSyncTime(); } catch (e) { showMessage(e.message || '加载知识条目失败'); }
        });
        document.getElementById('admin-items-next')?.addEventListener('click', async function () {
            if (state.paging.items.page >= state.paging.items.totalPages) return;
            state.paging.items.page += 1;
            try { await loadKnowledgeItems(); updateLastSyncTime(); } catch (e) { showMessage(e.message || '加载知识条目失败'); }
        });

        document.getElementById('admin-posts-prev')?.addEventListener('click', async function () {
            if (state.paging.posts.page <= 1) return;
            state.paging.posts.page -= 1;
            try { await loadPosts(); updateLastSyncTime(); } catch (e) { showMessage(e.message || '加载资讯失败'); }
        });
        document.getElementById('admin-posts-next')?.addEventListener('click', async function () {
            if (state.paging.posts.page >= state.paging.posts.totalPages) return;
            state.paging.posts.page += 1;
            try { await loadPosts(); updateLastSyncTime(); } catch (e) { showMessage(e.message || '加载资讯失败'); }
        });

        document.getElementById('admin-orders-prev')?.addEventListener('click', async function () {
            if (state.paging.orders.page <= 1) return;
            state.paging.orders.page -= 1;
            try { await loadOrders(); updateLastSyncTime(); } catch (e) { showMessage(e.message || '加载订单失败'); }
        });
        document.getElementById('admin-orders-next')?.addEventListener('click', async function () {
            if (state.paging.orders.page >= state.paging.orders.totalPages) return;
            state.paging.orders.page += 1;
            try { await loadOrders(); updateLastSyncTime(); } catch (e) { showMessage(e.message || '加载订单失败'); }
        });

        document.getElementById('admin-customOrders-prev')?.addEventListener('click', async function () {
            if (state.paging.customOrders.page <= 1) return;
            state.paging.customOrders.page -= 1;
            try { await loadCustomOrders(); updateLastSyncTime(); } catch (e) { showMessage(e.message || '加载定制订单失败'); }
        });
        document.getElementById('admin-customOrders-next')?.addEventListener('click', async function () {
            if (state.paging.customOrders.page >= state.paging.customOrders.totalPages) return;
            state.paging.customOrders.page += 1;
            try { await loadCustomOrders(); updateLastSyncTime(); } catch (e) { showMessage(e.message || '加载定制订单失败'); }
        });

        document.getElementById('admin-reports-prev')?.addEventListener('click', async function () {
            if (state.paging.reports.page <= 1) return;
            state.paging.reports.page -= 1;
            try { await loadReports(); updateLastSyncTime(); } catch (e) { showMessage(e.message || '加载报告失败'); }
        });
        document.getElementById('admin-reports-next')?.addEventListener('click', async function () {
            if (state.paging.reports.page >= state.paging.reports.totalPages) return;
            state.paging.reports.page += 1;
            try { await loadReports(); updateLastSyncTime(); } catch (e) { showMessage(e.message || '加载报告失败'); }
        });

        document.getElementById('admin-logout-btn')?.addEventListener('click', doLogout);

        document.addEventListener('click', async function (e) {
            const editCategoryBtn = e.target.closest('.admin-category-edit');
            if (editCategoryBtn) {
                const id = editCategoryBtn.dataset.id;
                const category = state.knowledgeCategories.find(item => String(item.id) === String(id));
                if (!category) {
                    showMessage('分类不存在或已被删除');
                    return;
                }
                fillCategoryForm(category);
                return;
            }

            const deleteCategoryBtn = e.target.closest('.admin-category-delete');
            if (deleteCategoryBtn) {
                const id = deleteCategoryBtn.dataset.id;
                if (!id) return;
                if (!confirm('确认删除该分类？分类下的知识条目会一并删除。')) return;
                try {
                    await deleteKnowledgeCategory(id);
                    const editingId = (document.getElementById('admin-category-id')?.value || '').trim();
                    if (editingId && String(editingId) === String(id)) {
                        resetCategoryForm();
                    }
                    state.paging.items.page = 1;
                    await Promise.all([loadKnowledgeCategories(), loadKnowledgeItems(), loadAdminDashboard()]);
                    updateLastSyncTime();
                } catch (err) {
                    showMessage(err.message || '删除分类失败');
                }
                return;
            }

            const editItemBtn = e.target.closest('.admin-item-edit');
            if (editItemBtn) {
                const id = editItemBtn.dataset.id;
                const item = state.knowledgeItems.find(row => String(row.id) === String(id));
                if (!item) {
                    showMessage('条目不存在或已被删除');
                    return;
                }
                fillItemForm(item);
                return;
            }

            const deleteItemBtn = e.target.closest('.admin-item-delete');
            if (deleteItemBtn) {
                const id = deleteItemBtn.dataset.id;
                if (!id) return;
                if (!confirm('确认删除该知识条目？')) return;
                try {
                    await deleteKnowledgeItem(id);
                    const editingId = (document.getElementById('admin-item-id')?.value || '').trim();
                    if (editingId && String(editingId) === String(id)) {
                        resetItemForm();
                    }
                    await Promise.all([loadKnowledgeItems(), loadAdminDashboard()]);
                    updateLastSyncTime();
                } catch (err) {
                    showMessage(err.message || '删除条目失败');
                }
                return;
            }

            const userActionBtn = e.target.closest('.admin-user-action');
            if (userActionBtn) {
                const id = userActionBtn.dataset.id;
                const action = userActionBtn.dataset.action;
                if (!id || !action) return;
                try {
                    if (action === 'disable') {
                        await updateUserStatus(id, 0);
                    } else if (action === 'enable') {
                        await updateUserStatus(id, 1);
                    } else if (action === 'set-admin') {
                        await updateUserRole(id, 'ADMIN');
                    } else if (action === 'set-user') {
                        await updateUserRole(id, 'USER');
                    }
                    await Promise.all([loadUsers(), loadAdminDashboard()]);
                    updateLastSyncTime();
                } catch (err) {
                    showMessage(err.message || '操作失败');
                }
                return;
            }

            const previewPostBtn = e.target.closest('.admin-post-preview-btn');
            if (previewPostBtn) {
                const id = previewPostBtn.dataset.id;
                const post = state.posts.find(row => String(row.id) === String(id));
                if (!post) {
                    showMessage('资讯不存在或已被删除');
                    return;
                }
                state.activePostPreview = post;
                renderPostPreview(post);
                await loadPosts();
                return;
            }

            const editPostBtn = e.target.closest('.admin-post-edit');
            if (editPostBtn) {
                const id = editPostBtn.dataset.id;
                const post = state.posts.find(row => String(row.id) === String(id));
                if (!post) {
                    showMessage('资讯不存在或已被删除');
                    return;
                }
                state.activePostPreview = post;
                renderPostPreview(post);
                openPostModal(post);
                await loadPosts();
                return;
            }

            const deletePostBtn = e.target.closest('.admin-post-delete');
            if (deletePostBtn) {
                const id = deletePostBtn.dataset.id;
                if (!id) return;
                if (!confirm('确认删除该资讯？')) return;
                try {
                    await apiRequest(`/admin/posts/${id}`, { method: 'DELETE' });
                    const editingId = (document.getElementById('admin-post-id')?.value || '').trim();
                    if (editingId && String(editingId) === String(id)) {
                        resetPostForm();
                    }
                    if (state.activePostPreview && String(state.activePostPreview.id) === String(id)) {
                        state.activePostPreview = null;
                    }
                    await Promise.all([loadPosts(), loadAdminDashboard()]);
                    updateLastSyncTime();
                } catch (err) {
                    showMessage(err.message || '删除失败');
                }
                return;
            }

            const orderActionBtn = e.target.closest('.admin-order-action');
            if (orderActionBtn) {
                const id = orderActionBtn.dataset.id;
                const nextStatus = orderActionBtn.dataset.status;
                if (!id || !nextStatus) return;
                const confirmText = nextStatus === 'CANCELLED'
                    ? '确认取消该订单？'
                    : `确认将订单状态更新为 ${nextStatus}？`;
                if (!confirm(confirmText)) return;
                try {
                    await updateOrderStatus(id, nextStatus);
                    await Promise.all([loadOrders(), loadAdminDashboard()]);
                    updateLastSyncTime();
                } catch (err) {
                    showMessage(err.message || '订单操作失败');
                }
                return;
            }

            const customOrderActionBtn = e.target.closest('.admin-custom-order-action');
            if (customOrderActionBtn) {
                const id = customOrderActionBtn.dataset.id;
                const nextStatus = customOrderActionBtn.dataset.status;
                if (!id || !nextStatus) return;
                const confirmText = nextStatus === 'CANCELLED'
                    ? '确认取消该定制订单？'
                    : `确认将定制订单状态更新为 ${nextStatus}？`;
                if (!confirm(confirmText)) return;
                try {
                    await updateCustomOrderStatus(id, nextStatus);
                    await loadCustomOrders();
                    updateLastSyncTime();
                } catch (err) {
                    showMessage(err.message || '定制订单操作失败');
                }
                return;
            }

            const customRematchBtn = e.target.closest('.admin-custom-order-rematch');
            if (customRematchBtn) {
                const id = customRematchBtn.dataset.id;
                if (!id) return;
                if (!confirm('确认重新自动分配工匠？')) return;
                try {
                    await reassignCustomOrderArtisan(id);
                    await loadCustomOrders();
                    updateLastSyncTime();
                } catch (err) {
                    showMessage(err.message || '工匠重匹配失败');
                }
                return;
            }

            const deleteReportBtn = e.target.closest('.admin-report-delete');
            if (deleteReportBtn) {
                const id = deleteReportBtn.dataset.id;
                if (!id) return;
                if (!confirm('确认删除该报告？')) return;
                try {
                    await deleteReport(id);
                    await Promise.all([loadReports(), loadAdminDashboard()]);
                    updateLastSyncTime();
                } catch (err) {
                    showMessage(err.message || '删除报告失败');
                }
            }
        });
    }

    function bindLoginForm() {
        const form = document.getElementById('admin-login-form');
        if (!form) return;
        form.addEventListener('submit', async function (e) {
            e.preventDefault();
            const err = document.getElementById('admin-login-error');
            if (err) err.textContent = '';
            const username = (document.getElementById('admin-username')?.value || '').trim();
            const password = (document.getElementById('admin-password')?.value || '').trim();
            if (!username || !password) {
                if (err) err.textContent = '请输入账号和密码';
                return;
            }
            const submitBtn = form.querySelector('button[type="submit"]');
            if (submitBtn) submitBtn.disabled = true;
            try {
                await performAdminLogin(username, password);
                showAdminLayout();
                setUserMeta(state.me);
                switchSection('dashboard-section');
                await ensureSectionData('dashboard-section', true).catch((loadErr) => {
                    showMessage(loadErr.message || '登录成功，但后台数据加载失败');
                });
                form.reset();
            } catch (ex) {
                if (err) err.textContent = ex.message || '登录失败';
            } finally {
                if (submitBtn) submitBtn.disabled = false;
            }
        });
    }

    async function init() {
        initBase();
        renderAdminStatusCard();
        bindAdminStatusCard();
        bindMenu();
        bindActions();
        bindLoginForm();
        resetCategoryForm();
        resetItemForm();
        resetPostForm();
        window.addEventListener('resize', scheduleDashboardChartRender);

        const ok = await verifyAdminSession();
        if (!ok) {
            showLogin('');
            return;
        }

        showAdminLayout();
        setUserMeta(state.me);
        switchSection('dashboard-section');
        try {
            await ensureSectionData('dashboard-section', true);
        } catch (e) {
            showMessage(e.message || '初始化后台失败');
        }
    }

    document.addEventListener('DOMContentLoaded', init);
})();
