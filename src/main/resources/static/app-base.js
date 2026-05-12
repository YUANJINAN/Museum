const API_BASE = '/api';
const storageKeys = {
    token: 'museum_token',
    user: 'museum_user'
};
const appState = {
    token: localStorage.getItem(storageKeys.token) || '',
    user: null,
    products: new Map()
};
const uiState = {
    toastTimer: null
};
const userPanelStorageKey = 'museum_user_panel_action';

function escapeHtml(value) {
    if (value === null || value === undefined) {
        return '';
    }
    return String(value)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function formatDate(value) {
    if (!value) return '';
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
        return String(value);
    }
    return date.toLocaleDateString();
}

function renderEmpty(container, message) {
    if (!container) return;
    container.innerHTML = `<div class="empty-state">${escapeHtml(message)}</div>`;
}

function renderLoadingCards(container, count, cardClass) {
    if (!container) return;
    const safeCount = Number.isFinite(Number(count)) ? Math.max(1, Number(count)) : 6;
    const cls = cardClass || 'news-card';
    let html = '';
    for (let i = 0; i < safeCount; i += 1) {
        html += `
            <div class="${cls} loading-card">
                <div class="loading-line loading-line-lg"></div>
                <div class="loading-line"></div>
                <div class="loading-line loading-line-sm"></div>
            </div>
        `;
    }
    container.innerHTML = html;
}

function setButtonLoading(button, loading, loadingText) {
    if (!button) return;
    const text = loadingText || '处理中...';
    if (loading) {
        button.disabled = true;
        if (!button.dataset.originalText) {
            button.dataset.originalText = button.innerHTML;
        }
        button.innerHTML = text;
    } else {
        button.disabled = false;
        if (button.dataset.originalText) {
            button.innerHTML = button.dataset.originalText;
            delete button.dataset.originalText;
        }
    }
}

function resolveUserPanelAction() {
    return appState.user ? 'profile' : 'login';
}

function requestUserPanel(action) {
    const safeAction = action || resolveUserPanelAction();
    if (typeof window.__museumOpenUserPanel === 'function') {
        window.__museumOpenUserPanel(safeAction);
        return;
    }
    try {
        sessionStorage.setItem(userPanelStorageKey, safeAction);
    } catch (e) {
        // ignore storage failures
    }
    window.location.href = 'index.html';
}

function isAdminSessionUser() {
    return !!appState.user && String(appState.user.role || '').toUpperCase() === 'ADMIN';
}

function buildUserStatusMarkup() {
    if (appState.user) {
        const name = escapeHtml(appState.user.displayName || appState.user.username || '用户');
        if (isAdminSessionUser()) {
            return `
                <button type="button" class="user-status-card user-status-card-admin" data-admin-return="true">
                    <span class="user-status-head">
                        <span class="user-status-avatar">管</span>
                        <span class="user-status-copy">
                            <strong class="user-status-title">${name}</strong>
                            <span class="user-status-meta">管理员身份浏览用户端，点击返回管理员中心</span>
                        </span>
                    </span>
                    <span class="user-status-foot">
                        <span class="user-status-tag">管理员在线</span>
                        <span class="user-status-action">返回后台</span>
                    </span>
                </button>
            `;
        }
        return `
            <button type="button" class="user-status-card" data-user-panel-trigger="profile">
                <span class="user-status-head">
                    <span class="user-status-avatar">${name.slice(0, 1).toUpperCase()}</span>
                    <span class="user-status-copy">
                        <strong class="user-status-title">${name}</strong>
                        <span class="user-status-meta">已登录，点击查看个人信息</span>
                    </span>
                </span>
                <span class="user-status-foot">
                    <span class="user-status-tag">当前在线</span>
                    <span class="user-status-action">查看资料</span>
                </span>
            </button>
        `;
    }
    return `
        <button type="button" class="user-status-card" data-user-panel-trigger="login">
            <span class="user-status-head">
                <span class="user-status-avatar">登</span>
                <span class="user-status-copy">
                    <strong class="user-status-title">未登录</strong>
                    <span class="user-status-meta">点击登录后查看和维护个人资料</span>
                </span>
            </span>
            <span class="user-status-foot">
                <span class="user-status-tag">账户入口</span>
                <span class="user-status-action">立即登录</span>
            </span>
        </button>
    `;
}

function updateUserStatus() {
    const statusEl = document.getElementById('user-status');
    if (!statusEl) return;
    statusEl.innerHTML = buildUserStatusMarkup();
    const adminTrigger = statusEl.querySelector('[data-admin-return]');
    if (adminTrigger) {
        adminTrigger.addEventListener('click', function () {
            window.location.href = 'admin.html';
        });
        return;
    }
    const trigger = statusEl.querySelector('[data-user-panel-trigger]');
    if (trigger) {
        trigger.addEventListener('click', function () {
            requestUserPanel(this.getAttribute('data-user-panel-trigger'));
        });
    }
}

function setToken(token) {
    appState.token = token || '';
    if (appState.token) {
        localStorage.setItem(storageKeys.token, appState.token);
    } else {
        localStorage.removeItem(storageKeys.token);
    }
}

function setUser(user) {
    appState.user = user || null;
    if (appState.user) {
        localStorage.setItem(storageKeys.user, JSON.stringify(appState.user));
    } else {
        localStorage.removeItem(storageKeys.user);
    }
    updateUserStatus();
}

function hydrateUserFromStorage() {
    try {
        const raw = localStorage.getItem(storageKeys.user);
        if (raw) {
            setUser(JSON.parse(raw));
        } else {
            updateUserStatus();
        }
    } catch (e) {
        updateUserStatus();
    }
}

function ensureToastHost() {
    let host = document.getElementById('global-toast-host');
    if (host) return host;
    host = document.createElement('div');
    host.id = 'global-toast-host';
    host.className = 'global-toast-host';
    document.body.appendChild(host);
    return host;
}

function showMessage(message, type) {
    const text = String(message || '').trim();
    if (!text) return;
    const toastType = type || 'info';
    try {
        const host = ensureToastHost();
        const toast = document.createElement('div');
        toast.className = `global-toast ${toastType}`;
        toast.textContent = text;
        host.innerHTML = '';
        host.appendChild(toast);
        requestAnimationFrame(function () {
            toast.classList.add('show');
        });
        if (uiState.toastTimer) {
            clearTimeout(uiState.toastTimer);
        }
        uiState.toastTimer = setTimeout(function () {
            toast.classList.remove('show');
            setTimeout(function () {
                if (toast.parentElement) toast.parentElement.removeChild(toast);
            }, 220);
        }, 2200);
    } catch (e) {
        alert(text);
    }
}

function applyImageFill(root) {
    const scope = root || document;
    const selector = [
        '.herb-image img',
        '.product-image img',
        '.map-container img',
        '.graph-preview img',
        '.box-img img'
    ].join(',');
    const images = scope.querySelectorAll(selector);
    images.forEach(img => {
        const parent = img.parentElement;
        if (!parent) return;
        const setBg = () => {
            const src = img.getAttribute('src') || '';
            if (!src) return;
            parent.classList.add('image-fill');
            parent.style.setProperty('--img-src', `url("${src}")`);
        };
        if (img.complete) {
            setBg();
        } else {
            img.addEventListener('load', setBg, { once: true });
        }
    });
}

async function apiRequest(path, options) {
    const opts = options || {};
    const headers = opts.headers || {};
    let body = opts.body;
    if (body && !(body instanceof FormData) && typeof body !== 'string') {
        body = JSON.stringify(body);
    }
    if (!headers['Content-Type'] && body && !(body instanceof FormData)) {
        headers['Content-Type'] = 'application/json';
    }
    if (appState.token) {
        headers['Authorization'] = 'Bearer ' + appState.token;
    }
    opts.headers = headers;
    opts.body = body;
    const response = await fetch(API_BASE + path, opts);
    let payload = null;
    try {
        payload = await response.json();
    } catch (e) {
        payload = null;
    }
    if (!response.ok || !payload || payload.code !== 0) {
        if (shouldClearAuthState(payload)) {
            setToken('');
            setUser(null);
        }
        throw new Error(payload && payload.message ? payload.message : '\u8bf7\u6c42\u5931\u8d25');
    }
    return payload.data;
}

function shouldClearAuthState(payload) {
    if (!payload || payload.code !== 401) {
        return false;
    }
    const message = String(payload.message || '').trim().toLowerCase();
    if (!message) {
        return true;
    }
    return message === 'unauthorized'
        || message === 'invalid token'
        || message.includes('token')
        || (message.includes('login') && (message.includes('expired') || message.includes('invalid')))
        || message.includes('\u672a\u767b\u5f55')
        || message.includes('\u767b\u5f55\u5df2\u8fc7\u671f')
        || message.includes('\u4ee4\u724c')
        || message.includes('\u8ba4\u8bc1');
}

function initSecurity() {
    // Intentionally left blank. Browser-level blocking does not improve security
    // and makes debugging, review, and acceptance testing harder.
}

function bindModalClose() {
    document.querySelectorAll('.modal-close').forEach(button => {
        button.addEventListener('click', function () {
            const modal = this.closest('.modal');
            if (modal) modal.classList.remove('active');
        });
    });
    document.querySelectorAll('.modal').forEach(modal => {
        modal.addEventListener('click', function (e) {
            if (e.target === this) {
                this.classList.remove('active');
            }
        });
    });
}

function enhanceImages(root) {
    const scope = root || document;
    const images = scope.querySelectorAll('img');
    images.forEach(img => {
        if (!img.getAttribute('loading')) {
            img.setAttribute('loading', 'lazy');
        }
        if (!img.getAttribute('decoding')) {
            img.setAttribute('decoding', 'async');
        }
    });
}

function bindEscapeClose() {
    document.addEventListener('keydown', function (e) {
        if (e.key !== 'Escape') return;
        document.querySelectorAll('.modal.active').forEach(modal => modal.classList.remove('active'));
        document.body.classList.remove('sidebar-open');
    });
}

function isPrimaryPageScroller(el) {
    if (!(el instanceof HTMLElement)) return false;
    return el.classList.contains('content') || el === document.body || el === document.documentElement;
}

function canScrollElement(el, axis) {
    if (!(el instanceof HTMLElement)) return false;
    const style = window.getComputedStyle(el);
    const overflow = axis === 'x' ? style.overflowX : style.overflowY;
    const isScrollable = /(auto|scroll|overlay)/.test(overflow);
    if (!isScrollable) return false;
    if (axis === 'x') {
        return el.scrollWidth > el.clientWidth + 1;
    }
    return el.scrollHeight > el.clientHeight + 1;
}

function findScrollableAncestor(start, axis, skipPrimary) {
    let node = start instanceof Element ? start : null;
    while (node && node !== document.body && node !== document.documentElement) {
        if (canScrollElement(node, axis) && !(skipPrimary && isPrimaryPageScroller(node))) {
            return node;
        }
        node = node.parentElement;
    }
    return null;
}

function findAnyScrollableAncestor(start) {
    let node = start instanceof Element ? start : null;
    while (node && node !== document.body && node !== document.documentElement) {
        if (canScrollElement(node, 'x') || canScrollElement(node, 'y')) {
            return node;
        }
        node = node.parentElement;
    }
    return null;
}

function bindWheelToHoveredScroller() {
    if (document.body.dataset.hoverWheelBound === 'true') return;
    document.body.dataset.hoverWheelBound = 'true';

    document.addEventListener('wheel', function (e) {
        if (!(e.target instanceof Element) || e.ctrlKey) return;

        const hoverTarget = document.elementFromPoint(e.clientX, e.clientY) || e.target;
        const verticalScroller = Math.abs(e.deltaY) > 0
            ? findScrollableAncestor(hoverTarget, 'y', true) || findScrollableAncestor(hoverTarget, 'y')
            : null;
        const horizontalScroller = Math.abs(e.deltaX) > 0
            ? findScrollableAncestor(hoverTarget, 'x', true) || findScrollableAncestor(hoverTarget, 'x')
            : null;
        const hoveredScroller = verticalScroller || horizontalScroller
            || findAnyScrollableAncestor(hoverTarget)
            || document.querySelector('.content')
            || document.scrollingElement;
        if (!hoveredScroller) return;

        let handled = false;

        if (verticalScroller && Math.abs(e.deltaY) > 0) {
            verticalScroller.scrollTop += e.deltaY;
            handled = true;
        }

        if (horizontalScroller && Math.abs(e.deltaX) > 0) {
            horizontalScroller.scrollLeft += e.deltaX;
            handled = true;
        }

        if (!handled && Math.abs(e.deltaY) > 0 && canScrollElement(hoveredScroller, 'x') && !canScrollElement(hoveredScroller, 'y')) {
            hoveredScroller.scrollLeft += e.deltaY;
            handled = true;
        }

        if (handled || hoveredScroller) {
            e.preventDefault();
            e.stopPropagation();
        }
    }, { passive: false, capture: true });
}

function ensureBackToTop() {
    if (document.body.classList.contains('admin-page')) return;
    if (document.getElementById('global-back-top')) return;

    const button = document.createElement('button');
    button.type = 'button';
    button.id = 'global-back-top';
    button.className = 'global-back-top';
    button.setAttribute('aria-label', '返回顶部');
    button.textContent = '↑';
    document.body.appendChild(button);

    const resolveScroller = () => {
        const content = document.querySelector('.content');
        if (!content) return document.documentElement;
        if (window.innerWidth <= 992) return document.documentElement;
        return content;
    };
    let scroller = resolveScroller();
    const getScrollTop = () => {
        if (scroller === document.documentElement) {
            return window.scrollY || document.documentElement.scrollTop || 0;
        }
        return scroller.scrollTop;
    };
    const setScrollTop = () => {
        if (scroller === document.documentElement) {
            window.scrollTo({ top: 0, behavior: 'smooth' });
            return;
        }
        scroller.scrollTo({ top: 0, behavior: 'smooth' });
    };
    const refresh = () => {
        scroller = resolveScroller();
        button.classList.toggle('show', getScrollTop() > 280);
    };

    button.addEventListener('click', setScrollTop);
    window.addEventListener('scroll', refresh, { passive: true });
    const contentScroller = document.querySelector('.content');
    if (contentScroller) {
        contentScroller.addEventListener('scroll', refresh, { passive: true });
    }
    window.addEventListener('resize', refresh, { passive: true });
    refresh();
}

function ensureMobileSidebarToggle() {
    if (document.body.classList.contains('admin-page')) return;
    const sidebar = document.querySelector('.sidebar');
    if (!sidebar) return;
    if (document.getElementById('mobile-nav-toggle')) return;

    const toggle = document.createElement('button');
    toggle.type = 'button';
    toggle.id = 'mobile-nav-toggle';
    toggle.className = 'mobile-nav-toggle';
    toggle.setAttribute('aria-label', '打开导航');
    toggle.textContent = '☰';

    const backdrop = document.createElement('div');
    backdrop.id = 'mobile-nav-backdrop';
    backdrop.className = 'mobile-nav-backdrop';
    backdrop.hidden = true;

    const open = () => {
        document.body.classList.add('sidebar-open');
        backdrop.hidden = false;
    };
    const close = () => {
        document.body.classList.remove('sidebar-open');
        backdrop.hidden = true;
    };

    toggle.addEventListener('click', function () {
        if (document.body.classList.contains('sidebar-open')) {
            close();
        } else {
            open();
        }
    });
    backdrop.addEventListener('click', close);
    sidebar.addEventListener('click', function (e) {
        const isLink = e.target.closest('a.nav-button, button.nav-button');
        if (!isLink) return;
        close();
    });
    window.addEventListener('resize', function () {
        if (window.innerWidth > 992) {
            close();
        }
    });

    document.body.appendChild(toggle);
    document.body.appendChild(backdrop);
}

function initBase() {
    initSecurity();
    hydrateUserFromStorage();
    bindModalClose();
    bindEscapeClose();
    bindWheelToHoveredScroller();
    enhanceImages();
    applyImageFill();
    ensureBackToTop();
    ensureMobileSidebarToggle();
}
