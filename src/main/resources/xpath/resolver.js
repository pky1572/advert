/*
 * 在目标页面内执行：校验 XPath 并返回首个命中元素的信息。
 * 参数为 XPath 字符串。
 */
return (function (xpath) {
    'use strict';
    var result;
    try {
        result = document.evaluate(xpath, document, null, 7, null);
    } catch (e) {
        return {
            valid: false,
            count: -1,
            message: e && e.message ? String(e.message) : String(e)
        };
    }

    var count = result.snapshotLength;
    if (count === 0) {
        return {
            valid: true,
            count: 0,
            message: 'XPath 语法正确，但没有命中任何元素'
        };
    }

    var element = result.snapshotItem(0);
    if (element && element.nodeType !== 1) {
        element = element.parentElement;
    }
    if (!element) {
        return {
            valid: true,
            count: count,
            message: '命中结果不是元素节点'
        };
    }

    var rect = element.getBoundingClientRect();
    var text = (element.innerText || element.textContent || '').replace(/\s+/g, ' ').trim();
    var outerHtml = element.outerHTML ? String(element.outerHTML) : '';
    if (outerHtml.length > 600) {
        outerHtml = outerHtml.substring(0, 600) + '...';
    }

    return {
        valid: true,
        count: count,
        tag: element.tagName.toLowerCase(),
        id: element.getAttribute('id') || '',
        className: element.getAttribute('class') || '',
        name: element.getAttribute('name') || '',
        text: text.substring(0, 200),
        outerHtml: outerHtml,
        rect: {
            x: rect.left,
            y: rect.top,
            width: rect.width,
            height: rect.height
        },
        inViewport: rect.bottom > 0 && rect.right > 0
            && rect.top < window.innerHeight && rect.left < window.innerWidth,
        viewportWidth: window.innerWidth,
        viewportHeight: window.innerHeight,
        scrollX: window.scrollX,
        scrollY: window.scrollY,
        pageUrl: location.href,
        pageTitle: document.title
    };
})(arguments[0]);
