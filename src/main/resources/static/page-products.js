const PRODUCT_ACTIVE_TAB_KEY = 'museum_products_active_tab';
const PRODUCT_SEARCH_KEY = 'museum_products_search';
const productLoadSeq = { 'derivative-products': 0, 'flash-sale': 0 };

function bindProductTabs() {
    document.querySelectorAll('#product-browse .product-tab-btn').forEach(button => {
        button.addEventListener('click', function () {
            const tabId = this.getAttribute('data-tab');
            sessionStorage.setItem(PRODUCT_ACTIVE_TAB_KEY, tabId || 'derivative-products');
            document.querySelectorAll('#product-browse .product-tab-btn').forEach(btn => btn.classList.remove('active'));
            this.classList.add('active');
            document.querySelectorAll('#product-browse .product-tab-content').forEach(content => content.classList.remove('active'));
            const target = document.getElementById(tabId);
            if (target) target.classList.add('active');
            if (tabId === 'my-orders') {
                loadMyOrders();
            } else {
                loadProductsForTab(tabId);
            }
        });
    });
}

function bindProductSearch() {
    const searchBtn = document.querySelector('.product-search-btn');
    const searchInput = document.querySelector('.product-search-input');
    if (searchBtn) {
        searchBtn.addEventListener('click', function () {
            performSearch();
        });
    }
    if (searchInput) {
        searchInput.addEventListener('input', function () {
            sessionStorage.setItem(PRODUCT_SEARCH_KEY, this.value || '');
        });
        searchInput.addEventListener('keypress', function (e) {
            if (e.key === 'Enter') {
                performSearch();
            }
        });
    }
    function performSearch() {
        const input = document.querySelector('.product-search-input');
        const searchTerm = input ? input.value.trim().toLowerCase() : '';
        sessionStorage.setItem(PRODUCT_SEARCH_KEY, searchTerm);
        const activeTab = document.querySelector('#product-browse .product-tab-btn.active')?.getAttribute('data-tab');
        if (!activeTab) return;
        if (activeTab === 'my-orders') {
            loadMyOrders();
            return;
        }
        loadProductsForTab(activeTab, searchTerm);
    }
}

async function loadProductsForTab(tabId, keyword) {
    if (tabId === 'my-orders') {
        await loadMyOrders();
        return;
    }
    let type = '';
    if (tabId === 'derivative-products') type = 'derivative';
    if (tabId === 'flash-sale') type = 'flash_sale';
    const searchKeyword = typeof keyword === 'string'
        ? keyword.trim().toLowerCase()
        : ((document.querySelector('.product-search-input')?.value || '').trim().toLowerCase());
    const params = [];
    if (type) params.push(`type=${encodeURIComponent(type)}`);
    if (searchKeyword) params.push(`q=${encodeURIComponent(searchKeyword)}`);
    const query = params.length > 0 ? `?${params.join('&')}` : '';

    let container = null;
    if (tabId === 'derivative-products') container = document.getElementById('derivative-products');
    if (tabId === 'flash-sale') container = document.getElementById('flash-sale');
    if (!container) return;
    if (typeof renderLoadingCards === 'function') {
        renderLoadingCards(container, 6, 'product-card');
    } else {
        container.innerHTML = '<p class="no-results">\u52a0\u8f7d\u4e2d...</p>';
    }
    productLoadSeq[tabId] = (productLoadSeq[tabId] || 0) + 1;
    const seq = productLoadSeq[tabId];
    try {
        const products = await apiRequest(`/products${query}`);
        if (seq !== productLoadSeq[tabId]) return;
        (products || []).forEach(p => appState.products.set(p.id, p));
        renderProducts(container, products || [], tabId);
    } catch (e) {
        if (seq !== productLoadSeq[tabId]) return;
        container.innerHTML = '<p class="no-results">\u8bf7\u6c42\u5931\u8d25</p>';
    }
}

function openProductDetailModal(product) {
    const modal = document.getElementById('productDetailModal');
    if (!modal || !product) return;
    const imageEl = document.getElementById('productDetailImage');
    const nameEl = document.getElementById('productDetailName');
    const priceEl = document.getElementById('productDetailPrice');
    const metaEl = document.getElementById('productDetailMeta');
    const descEl = document.getElementById('productDetailDesc');
    const buyBtn = document.getElementById('productDetailBuyBtn');
    const priceText = product.price != null ? `\u00A5${product.price}` : '';
    const originalText = product.originalPrice ? `  \u539F\u4EF7 \u00A5${product.originalPrice}` : '';
    const stockText = product.stock != null ? `\u5E93\u5B58\uFF1A${product.stock}` : '';
    if (imageEl) imageEl.src = product.imageUrl || '';
    if (nameEl) nameEl.textContent = product.name || '\u672A\u547D\u540D\u5546\u54C1';
    if (priceEl) priceEl.textContent = `${priceText}${originalText}`;
    if (metaEl) metaEl.textContent = stockText;
    if (descEl) descEl.textContent = product.description || '\u6682\u65E0\u8BE6\u7EC6\u4ECB\u7ECD';
    if (buyBtn) {
        const stock = product.stock == null ? null : Number(product.stock);
        const soldOut = stock != null && stock <= 0;
        buyBtn.dataset.id = soldOut ? '' : (product.id || '');
        buyBtn.disabled = soldOut;
        buyBtn.textContent = soldOut ? '\u5df2\u552e\u7f44' : '\u7ACB\u5373\u8D2D\u4E70';
    }
    modal.classList.add('active');
}

function bindProductCardClick(card, product) {
    if (!card) return;
    card.addEventListener('click', function (e) {
        if (e.target.closest('.product-buy-btn')) return;
        openProductDetailModal(product);
    });
}

function renderProducts(container, products, tabId) {
    container.innerHTML = '';
    if (!products || products.length === 0) {
        const keyword = (document.querySelector('.product-search-input')?.value || '').trim();
        container.innerHTML = `<p class="no-results">${keyword ? '未找到匹配商品' : '暂无商品'}</p>`;
        return;
    }
    const grid = document.createElement('div');
    grid.className = 'product-grid';
    products.forEach(product => {
        const card = document.createElement('div');
        card.className = 'product-card';
        const price = product.price != null ? `\u00A5${product.price}` : '';
        const original = product.originalPrice ? `<span class="original-price">\u00A5${product.originalPrice}</span>` : '';
        const stockInfo = product.stock != null ? `<div class="product-stock">\u5269\u4f59 ${product.stock}</div>` : '<div class="product-stock product-stock-muted">\u5e93\u5b58\u5f85\u66f4\u65b0</div>';
        const flashTag = tabId === 'flash-sale' ? '<div class="flash-sale-tag">\u79d2\u6740</div>' : '';
        const stock = product.stock == null ? null : Number(product.stock);
        const soldOut = stock != null && stock <= 0;
        const buyBtnHtml = soldOut
            ? '<button class="product-buy-btn" type="button" disabled>\u5df2\u552e\u7f44</button>'
            : `<button class="product-buy-btn" data-id="${product.id}" data-name="${escapeHtml(product.name || '')}">\u7acb\u5373\u8d2d\u4e70</button>`;
        const safeImageUrl = escapeHtml(product.imageUrl || '');
        card.innerHTML = `
            ${flashTag}
            <div class="product-image"><img src="${safeImageUrl}" alt="" /></div>
            <div class="product-info">
                <div class="product-name">${escapeHtml(product.name || '')}</div>
                <div class="product-price-row">
                    <div class="product-price">${price} ${original}</div>
                    ${stockInfo}
                </div>
                <div class="product-desc">${escapeHtml(product.description || '')}</div>
                ${buyBtnHtml}
            </div>
        `;
        bindProductCardClick(card, product);
        grid.appendChild(card);
    });
    container.appendChild(grid);
    if (typeof applyImageFill === 'function') {
        applyImageFill(container);
    }
}

function openPurchaseModal(product) {
    if (!product) return;
    const modal = document.getElementById('purchaseModal');
    modal.dataset.productId = product.id || '';
    modal.dataset.productStock = product.stock == null ? '' : String(product.stock);
    document.getElementById('purchaseProductName').textContent = `\u8d2d\u4e70 ${product.name || ''}`;
    const nameInput = document.getElementById('purchase-name');
    const phoneInput = document.getElementById('purchase-phone');
    const addressInput = document.getElementById('purchase-address');
    if (nameInput) {
        nameInput.value = (appState.user && (appState.user.displayName || appState.user.username)) || '';
    }
    if (phoneInput) {
        phoneInput.value = (appState.user && appState.user.phone) || '';
    }
    if (addressInput) addressInput.value = '';
    const qtyInput = document.getElementById('purchase-quantity');
    if (qtyInput) {
        const maxStock = product.stock == null ? null : Math.max(1, Number(product.stock));
        qtyInput.value = 1;
        if (maxStock != null && !Number.isNaN(maxStock)) {
            qtyInput.max = String(maxStock);
        } else {
            qtyInput.removeAttribute('max');
        }
    }
    modal.classList.add('active');
}

function bindPurchase() {
    const form = document.getElementById('purchase-form');
    if (!form) return;
    form.addEventListener('submit', async function (e) {
        e.preventDefault();
        if (!appState.token) {
            showMessage('\u8bf7\u5148\u767b\u5f55\u540e\u4e0b\u5355');
            return;
        }
        const modal = document.getElementById('purchaseModal');
        const productId = modal.dataset.productId;
        if (!productId) { showMessage('\u8bf7\u5148\u9009\u62e9\u5546\u54c1'); return; }
        const receiverName = document.getElementById('purchase-name').value.trim();
        const receiverPhone = document.getElementById('purchase-phone').value.trim();
        const receiverAddress = document.getElementById('purchase-address').value.trim();
        const qtyRaw = parseInt(document.getElementById('purchase-quantity').value, 10);
        const quantity = Number.isNaN(qtyRaw) ? 1 : qtyRaw;
        const maxStockRaw = parseInt(modal.dataset.productStock || '', 10);
        const maxStock = Number.isNaN(maxStockRaw) ? null : maxStockRaw;
        if (!receiverName || !receiverPhone || !receiverAddress) {
            showMessage('\u8bf7\u586b\u5199\u5b8c\u6574\u6536\u8d27\u4fe1\u606f');
            return;
        }
        if (quantity <= 0) {
            showMessage('\u8d2d\u4e70\u6570\u91cf\u5fc5\u987b\u5927\u4e8e 0');
            return;
        }
        if (maxStock != null && quantity > maxStock) {
            showMessage(`\u8d2d\u4e70\u6570\u91cf\u8d85\u8fc7\u5e93\u5b58\uff0c\u6700\u591a\u53ef\u8d2d\u4e70 ${maxStock} 件`);
            return;
        }
        const submitBtn = form.querySelector('button[type="submit"]');
        if (submitBtn) submitBtn.disabled = true;
        try {
            const order = await apiRequest('/orders', {
                method: 'POST',
                body: {
                    productId: Number(productId),
                    quantity: quantity,
                    receiverName,
                    receiverPhone,
                    receiverAddress
                }
            });
            showMessage(`\u4e0b\u5355\u6210\u529f\uff0c\u8ba2\u5355\u53f7: ${order.orderNo}`);
            modal.classList.remove('active');
            form.reset();
            const orderTabBtn = document.querySelector('#product-browse .product-tab-btn[data-tab="my-orders"]');
            if (orderTabBtn) {
                orderTabBtn.click();
            } else {
                await loadMyOrders();
            }
            await loadProductsForTab('derivative-products');
            await loadProductsForTab('flash-sale');
        } catch (e) {
            showMessage(e.message);
        } finally {
            if (submitBtn) submitBtn.disabled = false;
        }
    });
}

function bindProductBuyClick() {
    document.addEventListener('click', async function (e) {
        const buyBtn = e.target.closest('.product-buy-btn');
        if (buyBtn) {
            if (!appState.token) {
                showMessage('\u8bf7\u5148\u767b\u5f55\u540e\u4e0b\u5355');
                return;
            }
            const productId = buyBtn.getAttribute('data-id');
            const productName = buyBtn.getAttribute('data-name');
            const product = productId && appState.products.has(Number(productId))
                ? appState.products.get(Number(productId))
                : { id: productId ? Number(productId) : null, name: productName || '' };
            openPurchaseModal(product);
            return;
        }

        const detailBuyBtn = e.target.closest('.modal-product-buy-btn');
        if (detailBuyBtn) {
            if (!appState.token) {
                showMessage('\u8bf7\u5148\u767b\u5f55\u540e\u4e0b\u5355');
                return;
            }
            const productId = detailBuyBtn.getAttribute('data-id');
            const product = productId && appState.products.has(Number(productId))
                ? appState.products.get(Number(productId))
                : null;
            if (!product) return;
            const detailModal = document.getElementById('productDetailModal');
            if (detailModal) detailModal.classList.remove('active');
            openPurchaseModal(product);
            return;
        }

        const payBtn = e.target.closest('.order-pay-btn');
        if (payBtn) {
            const card = payBtn.closest('.news-card');
            const orderId = card?.dataset?.orderId;
            if (!orderId) return;
            payBtn.disabled = true;
            try {
                await apiRequest(`/orders/${orderId}/pay`, { method: 'POST' });
                showMessage('\u652f\u4ed8\u6210\u529f');
                await loadMyOrders();
            } catch (err) {
                showMessage(err.message);
            } finally {
                payBtn.disabled = false;
            }
            return;
        }

        const cancelBtn = e.target.closest('.order-cancel-btn');
        if (cancelBtn) {
            const card = cancelBtn.closest('.news-card');
            const orderId = card?.dataset?.orderId;
            if (!orderId) return;
            if (!confirm('\u786e\u5b9a\u53d6\u6d88\u8be5\u8ba2\u5355\u5417\uff1f')) return;
            cancelBtn.disabled = true;
            try {
                await apiRequest(`/orders/${orderId}/cancel`, { method: 'POST' });
                showMessage('\u8ba2\u5355\u5df2\u53d6\u6d88');
                await loadMyOrders();
                await loadProductsForTab('derivative-products');
                await loadProductsForTab('flash-sale');
            } catch (err) {
                showMessage(err.message);
            } finally {
                cancelBtn.disabled = false;
            }
        }
    });
}

function formatOrderStatus(status) {
    const map = {
        CREATED: '\u5df2\u4e0b\u5355',
        PAID: '\u5df2\u652f\u4ed8',
        SHIPPING: '\u914d\u9001\u4e2d',
        FINISHED: '\u5df2\u5b8c\u6210',
        CANCELLED: '\u5df2\u53d6\u6d88'
    };
    return map[String(status || '').toUpperCase()] || (status || '-');
}

function formatOrderMoney(value) {
    if (value === null || value === undefined || value === '') {
        return '\u00A50';
    }
    const amount = Number(value);
    if (!Number.isFinite(amount)) {
        return `\u00A5${value}`;
    }
    return Number.isInteger(amount) ? `\u00A5${amount}` : `\u00A5${amount.toFixed(2)}`;
}

function buildProductOrderStatusNote(status) {
    const map = {
        CREATED: '\u8ba2\u5355\u5df2\u751f\u6210\uff0c\u53ef\u7ee7\u7eed\u5b8c\u6210\u652f\u4ed8\u3002',
        PAID: '\u5546\u5bb6\u5df2\u786e\u8ba4\u4ed8\u6b3e\uff0c\u6b63\u5728\u51c6\u5907\u53d1\u8d27\u3002',
        SHIPPING: '\u8ba2\u5355\u6b63\u5728\u914d\u9001\u4e2d\uff0c\u8bf7\u7559\u610f\u6536\u8d27\u4fe1\u606f\u3002',
        FINISHED: '\u8ba2\u5355\u5df2\u5b8c\u6210\uff0c\u5546\u54c1\u5df2\u6210\u529f\u9001\u8fbe\u3002',
        CANCELLED: '\u8ba2\u5355\u5df2\u53d6\u6d88\uff0c\u4e0d\u518d\u7ee7\u7eed\u6d41\u8f6c\u3002'
    };
    return map[String(status || '').toUpperCase()] || '\u53ef\u5728\u6b64\u67e5\u770b\u8ba2\u5355\u8fdb\u5ea6\u4e0e\u6536\u8d27\u4fe1\u606f\u3002';
}

function renderProductOrderInfoCard(title, items) {
    const safeItems = (items || []).filter(item => item && item.label);
    if (!safeItems.length) {
        return '';
    }
    return `
        <section class="product-order-info-card">
            <div class="product-order-info-title">${escapeHtml(title || '')}</div>
            <div class="product-order-info-list">
                ${safeItems.map(item => `
                    <div class="product-order-info-item">
                        <div class="product-order-info-label">${escapeHtml(item.label || '')}</div>
                        <div class="product-order-info-value">${escapeHtml(item.value ?? '-')}</div>
                    </div>
                `).join('')}
            </div>
        </section>
    `;
}

function renderMyOrders(container, orders) {
    if (!container) return;
    container.innerHTML = '';
    if (!orders || orders.length === 0) {
        container.innerHTML = '<p class="no-results">\u6682\u65e0\u8ba2\u5355</p>';
        return;
    }
    const list = document.createElement('div');
    list.className = 'product-order-list';
    orders.forEach(order => {
        const card = document.createElement('div');
        const status = String(order.status || '').toUpperCase();
        const canPay = status === 'CREATED';
        const canCancel = status === 'CREATED' || status === 'PAID';
        const statusNote = buildProductOrderStatusNote(status);
        const statusBadgeClass = status === 'CANCELLED'
            ? 'order-status-badge cancelled'
            : status === 'FINISHED'
                ? 'order-status-badge finished'
                : status === 'PAID' || status === 'SHIPPING'
                    ? 'order-status-badge paid'
                    : 'order-status-badge created';
        const statusCardClass = status === 'CANCELLED'
            ? 'product-order-card product-order-status-cancelled'
            : status === 'FINISHED'
                ? 'product-order-card product-order-status-finished'
                : status === 'PAID' || status === 'SHIPPING'
                    ? 'product-order-card product-order-status-paid'
                    : 'product-order-card product-order-status-created';
        const actionHtml = `
            <div class="product-order-actions">
                ${canPay ? '<button type="button" class="btn btn-primary order-pay-btn">\u7acb\u5373\u652f\u4ed8</button>' : ''}
                ${canCancel ? '<button type="button" class="btn btn-secondary order-cancel-btn">\u53d6\u6d88\u8ba2\u5355</button>' : ''}
            </div>
        `;
        const summaryMarkup = `
            <div class="product-order-summary">
                <div class="product-order-chip">
                    <div class="product-order-chip-label">\u5546\u54c1</div>
                    <div class="product-order-chip-value">${escapeHtml(order.productName || '-')}</div>
                </div>
                <div class="product-order-chip">
                    <div class="product-order-chip-label">\u6570\u91cf</div>
                    <div class="product-order-chip-value">${escapeHtml(`${order.quantity || 1}\u4ef6`)}</div>
                </div>
                <div class="product-order-chip">
                    <div class="product-order-chip-label">\u603b\u4ef7</div>
                    <div class="product-order-chip-value">${escapeHtml(formatOrderMoney(order.price))}</div>
                </div>
                <div class="product-order-chip">
                    <div class="product-order-chip-label">\u6536\u8d27\u4eba</div>
                    <div class="product-order-chip-value">${escapeHtml(order.receiverName || '-')}</div>
                </div>
            </div>
        `;
        const infoCards = [
            renderProductOrderInfoCard('\u5546\u54c1\u4fe1\u606f', [
                { label: '\u5546\u54c1\u540d\u79f0', value: order.productName || '-' },
                { label: '\u8ba2\u5355\u72b6\u6001', value: formatOrderStatus(order.status) },
                { label: '\u4e0b\u5355\u6570\u91cf', value: `${order.quantity || 1}\u4ef6` },
                { label: '\u8ba2\u5355\u91d1\u989d', value: formatOrderMoney(order.price) }
            ]),
            renderProductOrderInfoCard('\u6536\u8d27\u4fe1\u606f', [
                { label: '\u8054\u7cfb\u4eba', value: order.receiverName || '-' },
                { label: '\u8054\u7cfb\u7535\u8bdd', value: order.receiverPhone || '-' },
                { label: '\u6536\u8d27\u5730\u5740', value: order.receiverAddress || '-' }
            ])
        ].filter(Boolean).join('');
        card.className = `news-card ${statusCardClass}`;
        card.dataset.orderId = String(order.id || '');
        card.innerHTML = `
            <div class="product-order-head">
                <div class="product-order-head-main">
                    <div class="product-order-kicker">\u5546\u54c1\u8ba2\u5355</div>
                    <div class="news-title">\u8ba2\u5355\u53f7\uff1a${escapeHtml(order.orderNo || '-')}</div>
                    <div class="product-order-subtitle">\u4e0b\u5355\u65f6\u95f4\uff1a${escapeHtml(formatDate(order.createdAt) || '-')}</div>
                    ${summaryMarkup}
                </div>
                <div class="product-order-head-side">
                    <span class="${statusBadgeClass}">${escapeHtml(formatOrderStatus(order.status))}</span>
                </div>
            </div>
            <div class="product-order-status-note">${escapeHtml(statusNote)}</div>
            <div class="product-order-info-grid">
                ${infoCards}
            </div>
            ${actionHtml}
        `;
        list.appendChild(card);
    });
    container.appendChild(list);
}

async function loadMyOrders() {
    const container = document.getElementById('my-orders');
    if (!container) return;
    if (!appState.token) {
        container.innerHTML = '<p class="no-results">\u8bf7\u5148\u767b\u5f55\u540e\u67e5\u770b\u8ba2\u5355</p>';
        return;
    }
    if (typeof renderLoadingCards === 'function') {
        renderLoadingCards(container, 3, 'news-card');
    } else {
        container.innerHTML = '<p class="no-results">\u52a0\u8f7d\u4e2d...</p>';
    }
    try {
        const orders = await apiRequest('/orders/mine');
        renderMyOrders(container, orders || []);
    } catch (e) {
        container.innerHTML = `<p class="no-results">${escapeHtml(e.message || '\u8bf7\u6c42\u5931\u8d25')}</p>`;
    }
}

function bindPurchaseCancel() {
    const cancelPurchaseBtn = document.querySelector('.cancel-purchase');
    if (cancelPurchaseBtn) {
        cancelPurchaseBtn.addEventListener('click', function () {
            document.getElementById('purchaseModal').classList.remove('active');
        });
    }
}

async function initProductsPage() {
    initBase();
    const savedKeyword = sessionStorage.getItem(PRODUCT_SEARCH_KEY) || '';
    const searchInput = document.querySelector('.product-search-input');
    if (searchInput) searchInput.value = savedKeyword;
    bindProductTabs();
    bindProductSearch();
    bindProductBuyClick();
    bindPurchase();
    bindPurchaseCancel();
    const savedTab = sessionStorage.getItem(PRODUCT_ACTIVE_TAB_KEY) || 'derivative-products';
    const validTab = ['derivative-products', 'flash-sale', 'my-orders'].includes(savedTab)
        ? savedTab
        : 'derivative-products';
    const tabBtn = document.querySelector(`#product-browse .product-tab-btn[data-tab="${validTab}"]`);
    if (tabBtn) {
        tabBtn.click();
    } else {
        await loadProductsForTab('derivative-products', savedKeyword);
    }
}

document.addEventListener('DOMContentLoaded', initProductsPage);






