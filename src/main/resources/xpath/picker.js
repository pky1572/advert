/*
 * 在目标页面内执行：根据视口坐标命中元素，并生成尽量简短且唯一的 XPath。
 * 通过 Selenium executeScript 注入，参数为 CSS 像素坐标 x、y。
 */
return (function (x, y) {
    'use strict';

    function literal(value) {
        if (value === null || value === undefined) {
            return null;
        }
        var v = String(value);
        if (v.indexOf("'") < 0) {
            return "'" + v + "'";
        }
        if (v.indexOf('"') < 0) {
            return '"' + v + '"';
        }
        return null;
    }

    function countXPath(xpath) {
        try {
            var result = document.evaluate(xpath, document, null, 7, null);
            return result.snapshotLength;
        } catch (e) {
            return -1;
        }
    }

    function isUnique(xpath) {
        return countXPath(xpath) === 1;
    }

    function nodeIndex(el) {
        var index = 1;
        var sibling = el;
        while ((sibling = sibling.previousElementSibling)) {
            if (sibling.tagName === el.tagName) {
                index++;
            }
        }
        return index;
    }

    function rawSegment(el) {
        var tag = el.tagName.toLowerCase();
        if (tag === 'html' || tag === 'body') {
            return tag;
        }
        return tag + '[' + nodeIndex(el) + ']';
    }

    function rawPath(el) {
        var parts = [];
        while (el && el.nodeType === 1) {
            parts.unshift(rawSegment(el));
            el = el.parentElement;
        }
        return '/' + parts.join('/');
    }

    function classTokens(el) {
        var value = el.getAttribute('class');
        if (!value) {
            return [];
        }
        var tokens = value.replace(/\s+/g, ' ').trim().split(' ');
        var result = [];
        for (var i = 0; i < tokens.length; i++) {
            var token = tokens[i];
            if (token && token.length <= 60 && token.indexOf("'") < 0 && token.indexOf('"') < 0) {
                result.push(token);
            }
        }
        return result;
    }

    function classSegment(el, token) {
        return el.tagName.toLowerCase()
            + "[contains(concat(' ', normalize-space(@class), ' '), ' " + token + " ')]";
    }

    function classyPath(el) {
        var parts = [];
        while (el && el.nodeType === 1) {
            var tag = el.tagName.toLowerCase();
            if (tag === 'html' || tag === 'body') {
                parts.unshift(tag);
            } else {
                var tokens = classTokens(el);
                if (tokens.length > 0) {
                    parts.unshift(classSegment(el, tokens[0]));
                } else {
                    parts.unshift(rawSegment(el));
                }
            }
            el = el.parentElement;
        }
        return '/' + parts.join('/');
    }

    function attributeCandidates(el) {
        var names = ['name', 'data-testid', 'data-test', 'data-id', 'data-qa',
            'aria-label', 'title', 'alt', 'placeholder', 'href'];
        var values = [];
        for (var i = 0; i < names.length; i++) {
            var value = el.getAttribute(names[i]);
            if (value && value.length <= 120) {
                values.push({name: names[i], value: value});
            }
        }
        for (var j = 0; j < el.attributes.length; j++) {
            var attr = el.attributes[j];
            if (/^data-[a-z0-9_-]+$/.test(attr.name) && attr.value
                && attr.value.length <= 80 && names.indexOf(attr.name) < 0) {
                values.push({name: attr.name, value: attr.value});
            }
        }
        return values;
    }

    function generateXPath(el) {
        var tag = el.tagName.toLowerCase();

        // 1. id 唯一时优先使用
        var id = el.getAttribute('id');
        if (id) {
            var idLiteral = literal(id);
            if (idLiteral) {
                var idPath = '//*[@id=' + idLiteral + ']';
                if (isUnique(idPath)) {
                    return idPath;
                }
            }
        }

        // 2. 稳定属性唯一时使用
        var attributes = attributeCandidates(el);
        for (var i = 0; i < attributes.length; i++) {
            var attrLiteral = literal(attributes[i].value);
            if (!attrLiteral) {
                continue;
            }
            var attrPath = '//' + tag + '[@' + attributes[i].name + '=' + attrLiteral + ']';
            if (isUnique(attrPath)) {
                return attrPath;
            }
        }

        // 3. 最近祖先 id + 相对路径
        var ancestor = el.parentElement;
        while (ancestor) {
            var ancestorId = ancestor.getAttribute('id');
            if (ancestorId) {
                var ancestorLiteral = literal(ancestorId);
                if (ancestorLiteral) {
                    var rootPath = '//*[@id=' + ancestorLiteral + ']';
                    if (isUnique(rootPath)) {
                        var relativeParts = [];
                        var cursor = el;
                        while (cursor && cursor !== ancestor) {
                            var cursorTag = cursor.tagName.toLowerCase();
                            var tokens = classTokens(cursor);
                            if (cursorTag !== 'html' && cursorTag !== 'body' && tokens.length > 0) {
                                relativeParts.unshift(classSegment(cursor, tokens[0]));
                            } else {
                                relativeParts.unshift(rawSegment(cursor));
                            }
                            cursor = cursor.parentElement;
                        }
                        var relativePath = rootPath + '/' + relativeParts.join('/');
                        if (isUnique(relativePath)) {
                            return relativePath;
                        }
                    }
                }
            }
            ancestor = ancestor.parentElement;
        }

        // 4. 带 class 的完整路径
        var classy = classyPath(el);
        if (isUnique(classy)) {
            return classy;
        }

        // 5. 目标节点用 class 修饰，祖先用序号路径
        var parent = el.parentElement;
        if (parent) {
            var parentPath = rawPath(parent);
            var classTokensOfElement = classTokens(el);
            for (var k = 0; k < classTokensOfElement.length; k++) {
                var candidate = parentPath + '/' + classSegment(el, classTokensOfElement[k]);
                if (isUnique(candidate)) {
                    return candidate;
                }
            }
        }

        // 6. 绝对序号路径一定唯一
        return rawPath(el);
    }

    var element = document.elementFromPoint(x, y);
    if (!element) {
        return {
            found: false,
            xpath: null,
            count: 0,
            viewportWidth: window.innerWidth,
            viewportHeight: window.innerHeight,
            scrollX: window.scrollX,
            scrollY: window.scrollY,
            message: '该位置没有可命中的元素'
        };
    }

    var xpath = generateXPath(element);
    var rect = element.getBoundingClientRect();
    var text = (element.innerText || element.textContent || '').replace(/\s+/g, ' ').trim();
    var outerHtml = element.outerHTML ? String(element.outerHTML) : '';
    if (outerHtml.length > 600) {
        outerHtml = outerHtml.substring(0, 600) + '...';
    }

    return {
        found: true,
        xpath: xpath,
        count: countXPath(xpath),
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
        viewportWidth: window.innerWidth,
        viewportHeight: window.innerHeight,
        scrollX: window.scrollX,
        scrollY: window.scrollY,
        pageUrl: location.href,
        pageTitle: document.title
    };
})(arguments[0], arguments[1]);
