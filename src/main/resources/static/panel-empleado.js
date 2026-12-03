(async () => {
    try {
        let r = await fetch('/api/csrf');
        if (!r.ok) throw Error();
        document.querySelector('#csrf').value = (await r.json()).token
    } catch (e) {
        console.error('No se pudo preparar el cierre de sesión')
    }
    const box = document.querySelector('#historial'),
        count = document.querySelector('#cantidad');
    const bs = n => new Intl.NumberFormat('es-BO', {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    }).format(Number(n) / 100) + ' Bs';
    async function cargar() {
        count.textContent = 'Actualizando…';
        try {
            let r = await fetch('/api/compras');
            if (!r.ok) throw Error();
            let data = await r.json();
            box.replaceChildren();
            count.textContent = data.length + ' compra(s)';
            if (!data.length) {
                let p = document.createElement('p');
                p.className = 'card empty';
                p.textContent = 'Todavía no hay compras registradas.';
                box.append(p);
                return
            }
            for (const c of data) {
                let card = document.createElement('article');
                card.className = 'sale';
                let info = document.createElement('div'),
                    name = document.createElement('div');
                name.className = 'sale-name';
                name.textContent = 'Compra #' + c.id + ' · ' + c.cliente;
                let date = document.createElement('p');
                date.textContent = String(c.fecha).replace('T', ' ').slice(0, 19);
                let items = document.createElement('p');
                items.textContent = (c.detalles || []).map(x => x.cantidad + ' × ' + x.producto_nombre).join(' · ');
                let total = document.createElement('div');
                total.className = 'sale-total';
                total.textContent = bs(c.total_centavos);
                info.append(name, date, items);
                card.append(info, total);
                box.append(card)
            }
        } catch (e) {
            box.replaceChildren();
            let p = document.createElement('p');
            p.className = 'card empty error';
            p.textContent = 'No se pudo cargar el historial. Comprueba la conexión y vuelve a intentar.';
            box.append(p);
            count.textContent = 'No disponible'
        }
    }
    document.querySelector('#actualizar').addEventListener('click', cargar);
    cargar()
})();
