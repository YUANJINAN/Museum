function setGraphState(container, message, withRetry) {
    if (!container) return;
    const retry = withRetry
        ? '<div style="margin-top:10px;"><button type="button" class="btn btn-secondary" id="graph-retry-btn">重试</button></div>'
        : '';
    container.innerHTML = `
        <div class="empty-state" style="padding:30px 8px;">
            <div>${escapeHtml(message || '')}</div>
            ${retry}
        </div>
    `;
    const retryBtn = document.getElementById('graph-retry-btn');
    if (retryBtn) {
        retryBtn.addEventListener('click', function () {
            loadGraphData();
        });
    }
}

async function loadGraphData() {
    const container = document.getElementById('graph-data');
    if (!container) return;
    setGraphState(container, '图谱加载中...');
    try {
        const data = await apiRequest('/graph');
        if (!data || !data.nodes || data.nodes.length === 0) {
            setGraphState(container, '暂无图谱数据');
            return;
        }
        const nodes = data.nodes || [];
        const edges = data.edges || [];
        const nodeMap = new Map();
        nodes.forEach(n => nodeMap.set(n.id, n));

        const ringConfig = buildRingConfig(nodes.length);
        const layout = buildGraphLayout(nodes, ringConfig);

        const edgeLines = edges.map((e, idx) => {
            const source = layout.positions.get(e.sourceId);
            const target = layout.positions.get(e.targetId);
            if (!source || !target) return '';
            const midX = (source.x + target.x) / 2;
            const midY = (source.y + target.y) / 2;
            return `
                <g class="graph-edge-group" data-edge-id="${idx}" data-source-id="${e.sourceId}" data-target-id="${e.targetId}">
                    <line class="graph-edge" x1="${source.x}" y1="${source.y}" x2="${target.x}" y2="${target.y}" />
                    <text class="graph-edge-label" x="${midX}" y="${midY}" text-anchor="middle">
                        ${escapeHtml(e.relation || '')}
                    </text>
                </g>
            `;
        }).join('');

        const nodeCircles = nodes.map((n, idx) => {
            const pos = layout.positions.get(n.id);
            if (!pos) return '';
            const fill = colorForType(n.nodeType, idx);
            return `
                <g class="graph-node" data-node-id="${n.id}" tabindex="0" role="button" aria-label="节点 ${escapeHtml(n.label || '')}">
                    <circle cx="${pos.x}" cy="${pos.y}" r="${layout.nodeRadius}" fill="${fill}"></circle>
                    <text x="${pos.x}" y="${pos.y + 4}" text-anchor="middle">
                        ${escapeHtml(n.label || '')}
                    </text>
                </g>
            `;
        }).join('');

        const legend = edges.slice(0, 8).map(e => {
            const source = nodeMap.get(e.sourceId)?.label || e.sourceId;
            const target = nodeMap.get(e.targetId)?.label || e.targetId;
            return `<span><i></i>${escapeHtml(source)} - ${escapeHtml(e.relation || '')} - ${escapeHtml(target)}</span>`;
        }).join('');

        const summaryCards = buildGraphSummaryCards(nodes, edges);

        container.innerHTML = `
            <h4>关系图谱摘要</h4>
            <div class="graph-row" style="display:flex;gap:10px;flex-wrap:wrap;margin-bottom:10px;">
                <span class="order-status-badge paid">节点：${nodes.length}</span>
                <span class="order-status-badge created">关系：${edges.length}</span>
            </div>
            <div class="graph-summary-grid">
                ${summaryCards}
            </div>
            <div class="graph-detail-panel" id="graph-node-detail">
                ${buildGraphDetailMarkup(null, [], nodeMap)}
            </div>
            <svg class="graph-svg" style="height:${layout.height}px;" viewBox="0 0 ${layout.width} ${layout.height}" preserveAspectRatio="xMidYMid meet">
                ${edgeLines}
                ${nodeCircles}
            </svg>
            <div class="graph-legend">
                ${legend || '<span><i></i>暂无关系</span>'}
            </div>
        `;
        bindGraphInteraction(container, nodes, edges);
    } catch (e) {
        setGraphState(container, '请求失败，请稍后重试', true);
    }
}

function buildRingConfig(count) {
    if (count <= 6) return [count];
    if (count <= 12) return [6, count - 6];
    if (count <= 18) return [6, 6, count - 12];
    const ringSize = 8;
    const rings = [];
    let remaining = count;
    while (remaining > 0) {
        const size = Math.min(ringSize, remaining);
        rings.push(size);
        remaining -= size;
    }
    return rings;
}

function buildGraphLayout(nodes, ringConfig) {
    const ringCount = ringConfig.length;
    const baseWidth = 600;
    const baseHeight = 320;
    const width = baseWidth + (ringCount - 1) * 140;
    const height = baseHeight + (ringCount - 1) * 120;
    const centerX = width / 2;
    const centerY = height / 2;
    const radiusStep = Math.min(centerX, centerY) / (ringCount + 1);
    const positions = new Map();
    let nodeIndex = 0;
    ringConfig.forEach((ringSize, ringIndex) => {
        const radius = radiusStep * (ringIndex + 1);
        const angleStep = (Math.PI * 2) / Math.max(ringSize, 1);
        for (let i = 0; i < ringSize; i += 1) {
            const node = nodes[nodeIndex];
            if (!node) break;
            const angle = i * angleStep - Math.PI / 2;
            const x = centerX + radius * Math.cos(angle);
            const y = centerY + radius * Math.sin(angle);
            positions.set(node.id, { x, y });
            nodeIndex += 1;
        }
    });
    const nodeRadius = nodes.length > 16 ? 16 : 20;
    return { width, height, positions, nodeRadius };
}

function colorForType(type, index) {
    const map = {
        craft: '#f8b400',
        topic: '#8d6cab',
        culture: '#2c786c',
        place: '#4a90a4',
        people: '#e07a5f'
    };
    if (type && map[type]) return map[type];
    const palette = ['#f8b400', '#2c786c', '#4a90a4', '#e07a5f', '#8d6cab', '#3d5a80'];
    return palette[index % palette.length];
}

function formatGraphNodeType(type) {
    const map = {
        craft: '技艺主题',
        topic: '专题线索',
        culture: '文化生活',
        place: '城市空间',
        people: '人物节点'
    };
    return map[String(type || '').toLowerCase()] || '综合节点';
}

function summarizeLabels(nodes, predicate, fallback) {
    const labels = nodes
        .filter(predicate)
        .slice(0, 4)
        .map(item => item.label)
        .filter(Boolean);
    return labels.length ? labels.join('、') : fallback;
}

function buildGraphSummaryCards(nodes, edges) {
    const placeCount = nodes.filter(item => String(item.nodeType || '').toLowerCase() === 'place').length;
    const cultureCount = nodes.filter(item => String(item.nodeType || '').toLowerCase() === 'culture').length;
    const craftCount = nodes.filter(item => String(item.nodeType || '').toLowerCase() === 'craft').length;
    const peopleCount = nodes.filter(item => String(item.nodeType || '').toLowerCase() === 'people').length;
    return [
        {
            title: `城市空间 ${placeCount}`,
            text: `已串联 ${summarizeLabels(nodes, item => String(item.nodeType || '').toLowerCase() === 'place', '汴京、临安等场景')} 等核心空间。`
        },
        {
            title: `生活文化 ${cultureCount}`,
            text: `围绕 ${summarizeLabels(nodes, item => String(item.nodeType || '').toLowerCase() === 'culture', '雅集、游赏、市井生活')} 展开日常与审美线索。`
        },
        {
            title: `非遗技艺 ${craftCount}`,
            text: `将 ${summarizeLabels(nodes, item => String(item.nodeType || '').toLowerCase() === 'craft', '点茶、汝瓷等技艺')} 与城市生活场景互相勾连。`
        },
        {
            title: `人物与传播 ${peopleCount}`,
            text: `共梳理 ${edges.length} 条关系，既能看到关键人物影响，也能看到海贸与物产流通。`
        }
    ].map(card => `
        <article class="graph-summary-card">
            <div class="graph-summary-title">${escapeHtml(card.title)}</div>
            <div class="graph-summary-text">${escapeHtml(card.text)}</div>
        </article>
    `).join('');
}

function buildGraphDetailMarkup(activeNode, relatedEdges, nodeMap) {
    if (!activeNode) {
        return `
            <div class="graph-detail-head">
                <div>
                    <div class="graph-detail-kicker">节点详情</div>
                    <div class="graph-detail-title">点击任一节点查看内容</div>
                </div>
            </div>
            <div class="graph-detail-text">这里会显示节点简介、节点类型以及与之直接相关的关系路径，便于顺着图谱继续阅读。</div>
        `;
    }

    const relationItems = relatedEdges.slice(0, 6).map(edge => {
        const source = nodeMap.get(edge.sourceId)?.label || edge.sourceId;
        const target = nodeMap.get(edge.targetId)?.label || edge.targetId;
        const direction = String(edge.sourceId) === String(activeNode.id)
            ? `${source} - ${edge.relation || '关联'} - ${target}`
            : `${target} - ${edge.relation || '关联'} - ${source}`;
        return `<span class="graph-detail-chip">${escapeHtml(direction)}</span>`;
    }).join('');

    return `
        <div class="graph-detail-head">
            <div>
                <div class="graph-detail-kicker">节点详情</div>
                <div class="graph-detail-title">${escapeHtml(activeNode.label || '-')}</div>
            </div>
            <span class="order-status-badge created">${escapeHtml(formatGraphNodeType(activeNode.nodeType))}</span>
        </div>
        <div class="graph-detail-text">${escapeHtml(activeNode.description || '暂无节点简介')}</div>
        <div class="graph-detail-relations">
            ${relationItems || '<span class="graph-detail-chip">暂无直接关系</span>'}
        </div>
    `;
}

function bindGraphInteraction(container, nodes, edges) {
    const svg = container.querySelector('.graph-svg');
    if (!svg) return;
    const nodeEls = Array.from(svg.querySelectorAll('.graph-node'));
    const edgeGroups = Array.from(svg.querySelectorAll('.graph-edge-group'));
    const detailPanel = container.querySelector('#graph-node-detail');
    const nodeMap = new Map();
    nodes.forEach(node => nodeMap.set(node.id, node));

    function renderNodeDetail(nodeId) {
        if (!detailPanel) return;
        if (!nodeId) {
            detailPanel.innerHTML = buildGraphDetailMarkup(null, [], nodeMap);
            return;
        }
        const activeNode = nodeMap.get(Number(nodeId)) || nodeMap.get(nodeId);
        if (!activeNode) {
            detailPanel.innerHTML = buildGraphDetailMarkup(null, [], nodeMap);
            return;
        }
        const relatedEdges = edges.filter(edge => String(edge.sourceId) === String(nodeId) || String(edge.targetId) === String(nodeId));
        detailPanel.innerHTML = buildGraphDetailMarkup(activeNode, relatedEdges, nodeMap);
    }

    function clearHighlight() {
        nodeEls.forEach(el => el.classList.remove('dim', 'highlight'));
        edgeGroups.forEach(el => {
            el.classList.remove('dim', 'highlight');
            const line = el.querySelector('.graph-edge');
            const label = el.querySelector('.graph-edge-label');
            if (line) line.classList.remove('dim', 'highlight');
            if (label) label.classList.remove('dim', 'highlight');
        });
        renderNodeDetail(null);
    }

    function highlightNode(nodeId) {
        const connected = new Set([String(nodeId)]);
        edgeGroups.forEach(group => {
            const sourceId = group.dataset.sourceId;
            const targetId = group.dataset.targetId;
            const isRelated = sourceId === String(nodeId) || targetId === String(nodeId);
            if (isRelated) {
                connected.add(sourceId);
                connected.add(targetId);
                group.classList.add('highlight');
                group.classList.remove('dim');
                const line = group.querySelector('.graph-edge');
                const label = group.querySelector('.graph-edge-label');
                if (line) line.classList.add('highlight');
                if (label) label.classList.add('highlight');
            } else {
                group.classList.add('dim');
                group.classList.remove('highlight');
                const line = group.querySelector('.graph-edge');
                const label = group.querySelector('.graph-edge-label');
                if (line) line.classList.add('dim');
                if (label) label.classList.add('dim');
            }
        });

        nodeEls.forEach(el => {
            const id = el.dataset.nodeId;
            if (connected.has(String(id))) {
                el.classList.add('highlight');
                el.classList.remove('dim');
            } else {
                el.classList.add('dim');
                el.classList.remove('highlight');
            }
        });
    }

    nodeEls.forEach(el => {
        const trigger = function (event) {
            if (event) event.stopPropagation();
            const nodeId = el.dataset.nodeId;
            if (!nodeId) return;
            const isActive = el.classList.contains('highlight') && !el.classList.contains('dim');
            if (isActive) {
                clearHighlight();
            } else {
                clearHighlight();
                highlightNode(nodeId);
                renderNodeDetail(nodeId);
            }
        };
        el.addEventListener('click', trigger);
        el.addEventListener('keydown', function (e) {
            if (e.key !== 'Enter' && e.key !== ' ') return;
            e.preventDefault();
            trigger(e);
        });
    });

    svg.addEventListener('click', function (event) {
        if (event.target === svg) {
            clearHighlight();
        }
    });

    const defaultNode = nodes.find(item => item.label === '《清明上河图》') || nodes[0];
    if (defaultNode && defaultNode.id != null) {
        highlightNode(defaultNode.id);
        renderNodeDetail(defaultNode.id);
    }
}

async function initGraphPage() {
    initBase();
    await loadGraphData();
}

document.addEventListener('DOMContentLoaded', initGraphPage);
