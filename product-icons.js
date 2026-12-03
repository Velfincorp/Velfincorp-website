/* Vel Fin Corp - product pictures (simple flat icons in the brand colours).
   window.vfcProductKind(productName, category, isPersonal) -> 'phone' | 'tv' | 'washing' | ...
   window.vfcProductIcon(productName, category, size, isPersonal) -> <svg> string
   window.vfcIconByKind(kind, size) -> <svg> string */
(function () {
    var N = '#0F1D36', N2 = '#1A2E52', G = '#C5A059', L = '#E2E8F0', S = '#94A3B8', W = '#FFFFFF';

    var ICONS = {
        phone:
            '<rect x="19" y="5" width="26" height="54" rx="6" fill="' + N + '"/>' +
            '<rect x="22.5" y="11" width="19" height="38" rx="2" fill="' + L + '"/>' +
            '<rect x="25.5" y="38" width="4" height="8" rx="1" fill="' + G + '"/>' +
            '<rect x="30.5" y="33" width="4" height="13" rx="1" fill="' + G + '"/>' +
            '<rect x="35.5" y="27" width="4" height="19" rx="1" fill="' + G + '"/>' +
            '<rect x="28.5" y="7.4" width="7" height="1.8" rx=".9" fill="' + S + '"/>' +
            '<circle cx="32" cy="54.2" r="1.7" fill="' + S + '"/>',
        tv:
            '<rect x="5" y="9" width="54" height="36" rx="4" fill="' + N + '"/>' +
            '<rect x="8.5" y="12.5" width="47" height="29" rx="2" fill="' + L + '"/>' +
            '<path d="M8.5 37 L23 25 L33 33 L43 21 L55.5 31 V39.5 a2 2 0 0 1 -2 2 H10.5 a2 2 0 0 1 -2 -2z" fill="' + G + '"/>' +
            '<circle cx="18" cy="21" r="3.2" fill="' + W + '"/>' +
            '<rect x="27" y="45" width="10" height="5" fill="' + N + '"/>' +
            '<rect x="17" y="50" width="30" height="4.5" rx="2.2" fill="' + N + '"/>',
        washing:
            '<rect x="9" y="4" width="46" height="56" rx="5" fill="' + N + '"/>' +
            '<rect x="9" y="17" width="46" height="2" fill="' + N2 + '"/>' +
            '<circle cx="19" cy="11" r="3" fill="' + G + '"/>' +
            '<rect x="35" y="8.5" width="14" height="5" rx="2.5" fill="' + L + '"/>' +
            '<circle cx="32" cy="39" r="16" fill="' + L + '"/>' +
            '<circle cx="32" cy="39" r="12" fill="#9DB4D3"/>' +
            '<path d="M20 39 Q26 34 32 39 T44 39 A12 12 0 0 1 20 39 Z" fill="' + G + '"/>',
        fridge:
            '<rect x="15" y="3" width="34" height="58" rx="4" fill="' + N + '"/>' +
            '<rect x="15" y="23" width="34" height="2" fill="' + N2 + '"/>' +
            '<rect x="19" y="7" width="20" height="13" rx="2" fill="' + N2 + '"/>' +
            '<rect x="19" y="29" width="20" height="26" rx="2" fill="' + N2 + '"/>' +
            '<rect x="42" y="9" width="3" height="9" rx="1.5" fill="' + G + '"/>' +
            '<rect x="42" y="30" width="3" height="15" rx="1.5" fill="' + G + '"/>' +
            '<rect x="19" y="61" width="5" height="2" fill="' + N + '"/><rect x="40" y="61" width="5" height="2" fill="' + N + '"/>',
        ac:
            '<rect x="5" y="10" width="54" height="24" rx="5" fill="' + L + '" stroke="' + N + '" stroke-width="2.6"/>' +
            '<rect x="11" y="16" width="16" height="4" rx="2" fill="' + N + '"/>' +
            '<circle cx="49" cy="18" r="2.3" fill="' + G + '"/>' +
            '<rect x="10" y="27" width="44" height="3" rx="1.5" fill="' + N + '"/>' +
            '<path d="M16 40 q4 6 0 13 M28 40 q4 6 0 13 M40 40 q4 6 0 13 M52 40 q4 6 0 13" stroke="' + G + '" stroke-width="3" fill="none" stroke-linecap="round"/>',
        laptop:
            '<rect x="11" y="10" width="42" height="30" rx="3.5" fill="' + N + '"/>' +
            '<rect x="14.5" y="13.5" width="35" height="23" rx="1.5" fill="' + L + '"/>' +
            '<rect x="19" y="27" width="5" height="6" rx="1" fill="' + G + '"/>' +
            '<rect x="26.5" y="22" width="5" height="11" rx="1" fill="' + G + '"/>' +
            '<rect x="34" y="17" width="5" height="16" rx="1" fill="' + G + '"/>' +
            '<path d="M4 44 h56 l-4.5 9 H8.5z" fill="' + N + '"/>' +
            '<rect x="26" y="44" width="12" height="2.2" rx="1.1" fill="' + S + '"/>',
        jewel:
            '<path d="M9 12 Q32 58 55 12" stroke="' + G + '" stroke-width="3.2" fill="none" stroke-linecap="round"/>' +
            '<path d="M9 12 Q32 58 55 12" stroke="' + N + '" stroke-width="3.2" fill="none" stroke-linecap="round" stroke-dasharray=".1 6.2" opacity=".55"/>' +
            '<path d="M32 36 l9 9 l-9 15 l-9 -15z" fill="' + G + '"/>' +
            '<path d="M23 45 h18 M32 36 l-3.5 9 l3.5 15 M32 36 l3.5 9 l-3.5 15" stroke="' + W + '" stroke-width="1.3" fill="none" opacity=".7"/>',
        furniture:
            '<rect x="11" y="16" width="42" height="24" rx="7" fill="' + N + '"/>' +
            '<rect x="12" y="31" width="40" height="15" rx="4" fill="' + G + '"/>' +
            '<rect x="4" y="27" width="13" height="23" rx="5.5" fill="' + N2 + '"/>' +
            '<rect x="47" y="27" width="13" height="23" rx="5.5" fill="' + N2 + '"/>' +
            '<rect x="11" y="50" width="3.5" height="7" rx="1" fill="' + N + '"/>' +
            '<rect x="49.5" y="50" width="3.5" height="7" rx="1" fill="' + N + '"/>',
        personal:
            '<rect x="5" y="14" width="42" height="27" rx="4" fill="' + L + '" stroke="' + N + '" stroke-width="2.6"/>' +
            '<circle cx="26" cy="27.5" r="7.5" fill="none" stroke="' + N + '" stroke-width="2.4"/>' +
            '<text x="26" y="32" text-anchor="middle" font-size="12" font-weight="800" fill="' + N + '" font-family="Manrope,Arial,sans-serif">&#8377;</text>' +
            '<circle cx="45" cy="44" r="13" fill="' + G + '" stroke="' + N + '" stroke-width="2.6"/>' +
            '<text x="45" y="49.5" text-anchor="middle" font-size="15" font-weight="800" fill="' + N + '" font-family="Manrope,Arial,sans-serif">&#8377;</text>',
        box:
            '<rect x="9" y="23" width="46" height="33" rx="3" fill="' + N + '"/>' +
            '<rect x="29" y="23" width="6" height="33" fill="' + G + '"/>' +
            '<path d="M32 23 C21 5 10 14 21 23 M32 23 C43 5 54 14 43 23" stroke="' + G + '" stroke-width="3.2" fill="none" stroke-linecap="round"/>'
    };

    function kind(productName, category, isPersonal) {
        var cat = String(category || '').toLowerCase();
        var t = (String(productName || '') + ' ' + cat).toLowerCase();
        if (isPersonal || cat === 'personal') return 'personal';
        if (/washing|washer|wash machine/.test(t)) return 'washing';
        if (/fridge|refrigerator|freezer/.test(t)) return 'fridge';
        if (/\bac\b|air ?con|cooler/.test(t)) return 'ac';
        if (/laptop|computer|tablet|\btab\b|ipad/.test(t)) return 'laptop';
        if (/\btv\b|television|\bled\b|smart ?tv/.test(t)) return 'tv';
        if (/jewel|gold|chain|\bring\b|necklace|bangle|nagai|thali|silver|diamond|ornament/.test(t)) return 'jewel';
        if (/sofa|furniture|\bcot\b|\bbed\b|table|chair|almirah|wardrobe|dining|mattress|shelf/.test(t)) return 'furniture';
        if (/mobile|phone|iphone|vivo|oppo|samsung|realme|redmi|xiaomi|oneplus|poco|iqoo|motorola|nokia|lava|android|smartphone/.test(t)) return 'phone';
        if (/jewel/.test(cat)) return 'jewel';
        if (/mobile/.test(cat)) return 'phone';
        if (/furniture/.test(cat)) return 'furniture';
        return 'box';
    }

    function byKind(k, size) {
        var s = size || 56;
        return '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="' + s + '" height="' + s + '" role="img" aria-hidden="true" focusable="false">' + (ICONS[k] || ICONS.box) + '</svg>';
    }

    window.vfcProductKind = kind;
    window.vfcIconByKind = byKind;
    window.vfcProductIcon = function (productName, category, size, isPersonal) {
        return byKind(kind(productName, category, isPersonal), size);
    };
})();
