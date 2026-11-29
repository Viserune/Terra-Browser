(() => {
    const installed = Symbol.for('com.terra.browser.viewportZoom');
    if (window !== window.top || document[installed]) return;
    const selector = 'meta[name="viewport" i]';
    const zoomRule = /(^|[,;\s]+)(user-scalable|initial-scale|maximum-scale|minimum-scale)(\s*=\s*)([^,;\s]+)/gi;
    let root;
    let head;
    let pending = false;
    let percent = 100;
    let overrideMeta = null;
    let appliedContent = '';
    let lastWidth = 0;
    let sizeChange = 0;

    // The browser may take over an inward pinch at minimum zoom. Keep the original
    // events so the native query sees preventDefault() even from a later listener.
    let firstTouch, secondTouch, lastMove;
    let pinchBlocked = false;
    const passiveCapture = { passive: true, capture: true };
    window.addEventListener('touchstart', event => {
        if (!event.isTrusted) return;
        if (event.touches.length === 1) {
            firstTouch = event;
            secondTouch = lastMove = null;
            pinchBlocked = false;
        } else if (event.touches.length === 2) {
            secondTouch = event;
        } else pinchBlocked = true;
    }, passiveCapture);
    window.addEventListener('touchmove', event => {
        if (!event.isTrusted || !secondTouch) return;
        if (lastMove && lastMove.defaultPrevented) pinchBlocked = true;
        lastMove = event;
    }, passiveCapture);
    function forgetPinch(event) {
        if (event.isTrusted) firstTouch = secondTouch = lastMove = null;
    }
    window.addEventListener('touchend', forgetPinch, passiveCapture);
    window.addEventListener('touchcancel', forgetPinch, passiveCapture);
    document[Symbol.for('com.terra.browser.allowsOverviewPinch')] = () => {
        if (pinchBlocked || [firstTouch, secondTouch, lastMove].some(event => event && event.defaultPrevented)) return false;
        if (!firstTouch || !secondTouch || !lastMove) return null;
        for (const touch of secondTouch.touches) {
            for (let node = touch.target; node; node = node.assignedSlot || node.parentNode || node.host) {
                if (node.nodeType !== 1) continue;
                const action = getComputedStyle(node).touchAction;
                if (action !== 'auto' && action !== 'manipulation' && !action.split(' ').includes('pinch-zoom')) return false;
            }
        }
        return true;
    };

    function viewWidth() {
        const v = window.visualViewport;
        return Math.round(v && v.width && v.scale ? v.width * v.scale : window.innerWidth || screen.width);
    }

    function applyReadingSize(authored) {
        if (percent === 100 && !overrideMeta) return;
        const width = viewWidth();
        if (!width) return;
        lastWidth = width;
        const values = {};
        const sizeRules = /(^|[,;\s]+)(width|initial-scale|minimum-scale|maximum-scale)(\s*=\s*)([^,;\s]+)/gi;
        const rest = authored.replace(sizeRules, (_, separator, key, equals, value) => {
            values[key.toLowerCase()] = value.toLowerCase();
            return separator;
        });
        // An unconfigured desktop page uses WebView's wide layout viewport. A responsive
        // page keeps the site's requested initial size, including zoomed-out layouts.
        const authoredWidth = values.width === 'device-width' ? width : Number(values.width);
        // WebView treats initial-scale=1 on its own as a device-width viewport.
        const requestedScale = Number(values['initial-scale']);
        const layoutWidth = authoredWidth > 0 ? authoredWidth : (requestedScale === 1 ? width : 980);
        const initial = requestedScale > 0 ? requestedScale : Math.min(1, width / layoutWidth);
        if (percent === 100) {
            // Removing the override restores automatic layout but Chromium can retain its last scale.
            // Give it the site's starting scale first, including wide pages without a viewport tag.
            overrideMeta.content = requestedScale > 0 ? authored :
                (authored || 'width=' + layoutWidth) + ', initial-scale=' + initial;
            overrideMeta.remove();
            overrideMeta = null;
            return;
        }
        const factor = percent / 100;
        const layout = Math.max(1, Math.round(Math.max(layoutWidth, width / initial) / factor));
        const scale = initial * factor;
        const rules = [rest.replace(/^[,;\s]+|[,;\s]+$/g, ''), 'width=' + layout, 'initial-scale=' + scale];
        if (Number(values['minimum-scale']) > 0) {
            rules.push('minimum-scale=' + Math.min(scale, Number(values['minimum-scale'])));
        }
        rules.push('maximum-scale=' + Math.max(5, scale, Number(values['maximum-scale']) || 0));
        const content = rules.filter(Boolean).join(', ');
        if (!overrideMeta) {
            overrideMeta = document.createElement('meta');
            overrideMeta.name = 'viewport';
        }
        if (overrideMeta.content !== content) overrideMeta.content = content;
        appliedContent = content;
        const metas = head.querySelectorAll(selector);
        if (metas[metas.length - 1] !== overrideMeta) head.appendChild(overrideMeta);
    }

    function readingAnchor() {
        const v = window.visualViewport;
        if (!v || !document.body || !document.scrollingElement) return null;
        for (const screenY of [48, 104]) {
            const y = v.offsetTop + Math.min(screenY / v.scale, v.height / 3);
            const x = v.offsetLeft + v.width * 0.35;
            const hit = document.elementFromPoint(x, y);
            if (!hit || hit === document.body || hit === document.documentElement) continue;
            let scroller = document.scrollingElement;
            let pinned = false;
            for (let parent = hit; parent && parent !== document.documentElement; parent = parent.parentElement) {
                const style = getComputedStyle(parent);
                if (style.position === 'fixed' || style.position === 'sticky') pinned = true;
                if (scroller === document.scrollingElement && parent.scrollTop > 0 &&
                    /^(auto|scroll|overlay)$/.test(style.overflowY)) scroller = parent;
            }
            if (pinned || (scroller === document.scrollingElement ? v.pageTop : scroller.scrollTop) < 2) continue;
            const caret = document.caretRangeFromPoint && document.caretRangeFromPoint(x, y);
            let target = hit;
            let fraction = 0;
            if (caret && caret.startContainer.nodeType === 3 && hit.contains(caret.startContainer) &&
                caret.startContainer.length) {
                const text = caret.startContainer;
                const start = Math.min(caret.startOffset, text.length - 1);
                caret.setStart(text, start);
                caret.setEnd(text, start + 1);
                target = caret;
            } else {
                const box = hit.getBoundingClientRect();
                fraction = box.height ? Math.max(0, Math.min(1, (y - box.top) / box.height)) : 0;
            }
            const rect = target.getBoundingClientRect();
            return { hit, target, scroller, fraction, screenY: (rect.top + rect.height * fraction - v.offsetTop) * v.scale };
        }
        return null;
    }

    function keepReadingPosition(anchor, change) {
        const align = () => {
            if (change !== sizeChange || !anchor.hit.isConnected) return;
            const v = window.visualViewport;
            const rect = anchor.target.getBoundingClientRect();
            if (!rect.height) return;
            const delta = rect.top + rect.height * anchor.fraction - v.offsetTop - anchor.screenY / v.scale;
            if (Math.abs(delta * v.scale) >= 1) anchor.scroller.scrollBy({ top: delta, behavior: 'instant' });
        };
        // Width and visual scale can commit on separate frames. Both corrections precede paint.
        align();
        requestAnimationFrame(() => { align(); requestAnimationFrame(align); });
    }

    function update() {
        pending = false;
        if (!head) return;
        let changed = false;
        let lastAuthored = '';
        // A site that introduces its viewport after load may reuse our temporary meta element.
        if (overrideMeta && (overrideMeta.content !== appliedContent || !overrideMeta.matches(selector))) {
            overrideMeta = null;
        }
        for (const meta of head.querySelectorAll(selector)) {
            if (meta === overrideMeta) continue;
            const authored = meta.content;
            const scales = {};
            let match;
            while ((match = zoomRule.exec(authored))) {
                const scale = Number(match[4]);
                if (Number.isFinite(scale) && scale > 0) scales[match[2].toLowerCase()] = scale;
            }
            const floor = scales['minimum-scale'] || 0;
            const ceiling = Math.max(floor, scales['maximum-scale'] || Infinity);
            const originalInitial = scales['initial-scale'];
            const initial = Math.max(floor, Math.min(originalInitial || 1, ceiling));
            let content = authored.replace(zoomRule, (rule, separator, key, equals, value) => {
                // Mobile Safari allows at least 5x magnification and a return to 1x.
                // A page can still offer a wider range, or own a gesture through touch-action.
                const scale = Number(value);
                switch (key.toLowerCase()) {
                    case 'initial-scale':
                        // Keep the opening size when the original limits clamped the requested scale.
                        if (originalInitial && initial !== originalInitial) value = String(initial);
                        else return rule;
                        break;
                    case 'user-scalable':
                        if (/^(no|false)$/i.test(value) || scale === 0) value = 'yes';
                        else return rule;
                        break;
                    case 'maximum-scale':
                        if (scale >= 0 && scale < 5) value = '5';
                        else return rule;
                        break;
                    case 'minimum-scale':
                        if (Number.isFinite(scale) && scale > 1) value = '1';
                        else return rule;
                        break;
                }
                return separator + key + equals + value;
            });
            if (content !== authored && !originalInitial && initial !== 1 &&
                /(?:^|[\s,;])width\s*=\s*device-width(?:$|[\s,;])/i.test(content)) {
                content += ', initial-scale=' + initial;
            }
            if (content !== authored) {
                meta.content = content;
                changed = true;
            }
            lastAuthored = content;
        }
        applyReadingSize(lastAuthored);
        if (changed && document.body) {
            // After the first layout Chromium can retain its old pinch hit-test regions.
            // A temporary empty layer refreshes them without touching the site's gesture styles.
            const layer = document.createElement('span');
            layer.setAttribute('aria-hidden', 'true');
            layer.style.cssText = 'position:fixed;left:0;top:0;width:1px;height:1px;background:transparent;pointer-events:none;will-change:transform';
            document.body.appendChild(layer);
            requestAnimationFrame(() => requestAnimationFrame(() => layer.remove()));
        }
    }

    function observeHead() {
        observer.disconnect();
        root = document.documentElement;
        observer.observe(document, { childList: true });
        if (!root) return;
        if (root.localName !== 'html') return;
        head = document.head;
        observer.observe(root, { childList: true });
        if (head) observer.observe(head, {
            attributes: true, attributeOldValue: true, attributeFilter: ['name', 'content'], childList: true, subtree: true,
        });
        update();
    }
    const observer = new MutationObserver(records => {
        if (root !== document.documentElement || head !== document.head) return observeHead();
        const viewportNode = node => node.nodeType === 1 && node.matches(selector);
        const viewportChanged = records.some(record => record.type === 'attributes'
            ? record.target.matches(selector) || record.target === overrideMeta ||
                (record.attributeName === 'name' && record.oldValue && record.oldValue.toLowerCase() === 'viewport')
            : Array.from(record.addedNodes).some(viewportNode) || Array.from(record.removedNodes).some(viewportNode));
        if (viewportChanged && document.readyState === 'loading') {
            update();
        } else if (viewportChanged && !pending) {
            pending = true;
            requestAnimationFrame(update);
        }
    });
    document[installed] = (value, keepPosition) => {
        if (!Number.isInteger(value) || value < 50 || value > 300 || value === percent) return;
        const change = ++sizeChange;
        const anchor = keepPosition ? readingAnchor() : null;
        percent = value;
        update();
        if (anchor) keepReadingPosition(anchor, change);
    };
    function viewportResized() {
        if (percent !== 100 && viewWidth() !== lastWidth && !pending) {
            pending = true;
            requestAnimationFrame(update);
        }
    }
    window.addEventListener('resize', viewportResized);
    if (window.visualViewport) window.visualViewport.addEventListener('resize', viewportResized);
    observeHead();
})();
