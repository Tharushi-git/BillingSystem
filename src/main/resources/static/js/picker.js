(function () {
    'use strict';

    var form = document.querySelector('form[data-picker]');
    if (!form) { return; }
    var taxRate = parseFloat(form.getAttribute('data-tax-rate')) || 0;
    var grid = document.getElementById('grid');
    var cards = Array.prototype.slice.call(grid.querySelectorAll('.item'));
    var chips = Array.prototype.slice.call(document.querySelectorAll('.chip'));
    var search = document.getElementById('search');
    var noMatch = document.getElementById('noMatch');
    var list = document.getElementById('cartLines');
    var emptyMsg = document.getElementById('emptyCart');
    var hidden = document.getElementById('hidden');
    var cartError = document.getElementById('cartError');
    var submitBtn = form.querySelector('#submitBtn');
    var submitLabel = submitBtn.textContent;

    var cart = {};      // item id -> item with its quantity
    var order = [];     // item ids in the order they were added
    var activeCat = '';

    document.getElementById('taxLabel').textContent = 'Tax (' + Math.round(taxRate * 1000) / 10 + '%)';

    function money(n) {
        return n.toLocaleString('en-US', {minimumFractionDigits: 2, maximumFractionDigits: 2});
    }

    function itemFromCard(card) {
        return {
            id: card.getAttribute('data-id'),
            name: card.getAttribute('data-name'),
            price: parseFloat(card.getAttribute('data-price')),
            stock: parseInt(card.getAttribute('data-stock'), 10),
            icon: card.getAttribute('data-icon'),
            img: card.getAttribute('data-img'),
            qty: 0
        };
    }

    function add(card) {
        var id = card.getAttribute('data-id');
        var item = cart[id];
        if (!item) {
            item = itemFromCard(card);
            cart[id] = item;
            order.push(id);
        }
        if (item.qty >= item.stock) { return; }
        item.qty += 1;
        render();
    }

    function change(id, delta) {
        var item = cart[id];
        if (!item) { return; }
        var qty = item.qty + delta;
        if (qty > item.stock) { qty = item.stock; }
        if (qty < 1) { remove(id); return; }
        item.qty = qty;
        render();
    }

    function remove(id) {
        delete cart[id];
        order = order.filter(function (x) { return x !== id; });
        render();
    }

    function thumb(item) {
        var box = document.createElement('span');
        box.className = 'thumb';
        if (item.img) {
            var img = document.createElement('img');
            img.src = item.img;
            img.alt = '';
            box.appendChild(img);
        } else {
            box.textContent = item.icon;
        }
        return box;
    }

    function button(label, cls, title, handler) {
        var b = document.createElement('button');
        b.type = 'button';
        b.className = cls;
        b.textContent = label;
        b.title = title;
        b.setAttribute('aria-label', title);
        b.addEventListener('click', handler);
        return b;
    }

    function text(tag, cls, value) {
        var el = document.createElement(tag);
        if (cls) { el.className = cls; }
        el.textContent = value;
        return el;
    }

    function render() {
        var subtotal = 0;
        list.innerHTML = '';

        order.forEach(function (id) {
            var item = cart[id];
            var li = document.createElement('li');

            li.appendChild(thumb(item));

            var info = text('span', 'info', '');
            info.appendChild(text('strong', '', item.name));
            info.appendChild(text('small', '', 'Rs. ' + money(item.price) + ' each'));
            li.appendChild(info);

            var qty = text('span', 'qty', '');
            qty.appendChild(button('\u2212', 'qty-btn', 'One less ' + item.name, function () { change(id, -1); }));
            qty.appendChild(text('span', 'n', String(item.qty)));
            qty.appendChild(button('+', 'qty-btn', 'One more ' + item.name, function () { change(id, 1); }));
            li.appendChild(qty);

            li.appendChild(text('span', 'line', money(item.price * item.qty)));
            li.appendChild(button('\u00d7', 'x', 'Remove ' + item.name, function () { remove(id); }));

            list.appendChild(li);
            subtotal += item.price * item.qty;
        });

        var tax = Math.round(subtotal * taxRate * 100) / 100;
        document.getElementById('subtotal').textContent = money(subtotal);
        document.getElementById('tax').textContent = money(tax);
        document.getElementById('total').textContent = money(subtotal + tax);
        emptyMsg.hidden = order.length > 0;
        if (order.length > 0) { cartError.hidden = true; }

        cards.forEach(function (card) {
            var item = cart[card.getAttribute('data-id')];
            card.querySelector('.badge').textContent = item ? String(item.qty) : '';
            card.classList.toggle('picked', !!item);
        });
    }

    function applyFilter() {
        var query = search.value.trim().toLowerCase();
        var shown = 0;
        cards.forEach(function (card) {
            var okCat = !activeCat || card.getAttribute('data-cat') === activeCat;
            var okText = !query || card.getAttribute('data-name').toLowerCase().indexOf(query) !== -1;
            var show = okCat && okText;
            card.hidden = !show;
            if (show) { shown += 1; }
        });
        noMatch.hidden = shown !== 0 || cards.length === 0;
    }

    grid.addEventListener('click', function (e) {
        var card = e.target.closest('.item');
        if (card && !card.disabled) { add(card); }
    });

    chips.forEach(function (chip) {
        chip.addEventListener('click', function () {
            activeCat = chip.getAttribute('data-cat') || '';
            chips.forEach(function (c) { c.classList.toggle('on', c === chip); });
            applyFilter();
        });
    });

    search.addEventListener('input', applyFilter);

    function hiddenInput(name, value) {
        var input = document.createElement('input');
        input.type = 'hidden';
        input.name = name;
        input.value = value;
        return input;
    }

    form.addEventListener('submit', function (e) {
        if (order.length === 0) {
            e.preventDefault();
            cartError.hidden = false;
            return;
        }
        hidden.innerHTML = '';
        order.forEach(function (id) {
            hidden.appendChild(hiddenInput('productId', id));
            hidden.appendChild(hiddenInput('quantity', cart[id].qty));
        });
        submitBtn.disabled = true;
        submitBtn.textContent = 'Please wait...';
    });

    // Coming back with the browser's Back button should not leave the button locked.
    window.addEventListener('pageshow', function () {
        submitBtn.disabled = false;
        submitBtn.textContent = submitLabel;
    });

    render();
})();
