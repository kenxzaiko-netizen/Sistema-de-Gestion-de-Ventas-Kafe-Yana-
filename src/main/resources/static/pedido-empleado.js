(async () => {
    const $ = x => document.querySelector(x),
        money = x => (x / 100).toFixed(2) + ' Bs';
    let csrf, actual = null,
        lista = [];
    const el = (t, v) => {
        const n = document.createElement(t);
        if (v !== undefined) n.textContent = v;
        return n
    };
    async function api(url, body) {
        const r = await fetch(url, body ? {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    [csrf.headerName]: csrf.token
                },
                body: JSON.stringify(body)
            } :
            {}
        );
        if (!r.ok) {
            const e = await r.json().catch(() => ({}));
            throw Error(e.message || e.error || 'No se pudo completar la operación')
        }
        return r.json()
    }
    async function cargar() {
        lista = await api('/api/pedidos');
        const tbody = $('#pedidos');
        tbody.replaceChildren();
        for (const p of lista) {
            const tr = el('tr');
            for (const v of ['#' + p.id, p.modalidad === 'MESA' ? 'Mesa ' + p.mesa : 'Para llevar', p.cliente, p.articulos.map(a => a.cantidad + ' × ' + a.nombre).join(' · '), money(p.total_centavos), p.estado]) tr.append(el('td', v));
            const td = el('td');
            if (p.estado === 'PENDIENTE') {
                const b = el('button', 'Registrar pago');
                b.onclick = () => {
                    actual = p;
                    $('#cobro').hidden = false;
                    $('#pedido-cobro').textContent = 'Pedido #' + p.id + ' · ' + p.cliente + ' · ' + money(p.total_centavos);
                    $('#cobro').scrollIntoView({
                        behavior: 'smooth'
                    })
                };
                td.append(b)
            } else {
                td.textContent = p.metodo_pago;
                const b = el('button', 'Comprobante');
                b.onclick = () => ticket(p);
                td.append(b)
            }
            tr.append(td);
            tbody.append(tr)
        }
        if (!lista.length) {
            const tr = el('tr'),
                td = el('td', 'Sin pedidos todavía');
            td.colSpan = 7;
            tr.append(td);
            tbody.append(tr)
        }
    }

    function ticket(p) {
        const t = $('#ticket');
        t.hidden = false;
        t.textContent = 'KAFE YANA — COMPROBANTE DE DEMOSTRACIÓN\nPedido #' + p.id + '\nCliente: ' + p.cliente + '\n' + (p.modalidad === 'MESA' ? 'Mesa ' + p.mesa : 'Para llevar') + '\n' + p.articulos.map(a => a.cantidad + ' × ' + a.nombre + ': ' + money(a.cantidad * a.precio_centavos)).join('\n') + '\nTotal: ' + money(p.total_centavos) + '\nMétodo: ' + p.metodo_pago + '\nNo es factura fiscal ni confirma un pago bancario.';
        t.style.whiteSpace = 'pre-line';
        const b = el('button', 'Imprimir');
        b.onclick = () => window.print();
        t.append(el('br'), b);
        t.scrollIntoView({
            behavior: 'smooth'
        })
    }
    $('#pagar').onclick = async () => {
        if (!actual) return;
        const b = $('#pagar');
        b.disabled = true;
        try {
            await api('/api/pedidos/' + actual.id + '/pago', {
                metodo: $('#metodo').value,
                empleadoId: Number($('#atendio').value)
            });
            $('#cobro').hidden = true;
            $('#aviso').textContent = 'Pago registrado';
            const id = actual.id;
            await cargar();
            ticket(lista.find(p => p.id === id));
            actual = null
        } catch (e) {
            $('#aviso').textContent = e.message
        } finally {
            b.disabled = false
        }
    };
    try {
        csrf = await api('/api/csrf');
        $('#csrf').value = csrf.token;
        $('#atendio').append(new Option('Selecciona quien atendió', ''));
        for (const e of await api('/api/pedidos/equipo')) $('#atendio').append(new Option(e.nombre, e.id));
        await cargar();
        setInterval(() => cargar().catch(() => {}), 15000)
    } catch (e) {
        $('#aviso').textContent = e.message
    }
    $('#actualizar').onclick = () => cargar().catch(e => $('#aviso').textContent = e.message);
})();
