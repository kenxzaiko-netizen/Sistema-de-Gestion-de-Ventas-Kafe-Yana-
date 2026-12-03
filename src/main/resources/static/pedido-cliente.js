(async () => {
    const $ = x => document.querySelector(x),
        money = x => (x / 100).toFixed(2) + ' Bs',
        key = 'kafeYanaCarrito';
    let csrf, productos = [],
        carrito = {};
    const el = (tag, t) => {
        const n = document.createElement(tag);
        if (t !== undefined) n.textContent = t;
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
            let e = await r.json().catch(() => ({}));
            throw Error(e.message || e.error || 'No se pudo completar la operación')
        }
        return r.json()
    }

    function pintar() {
        const lista = $('#lista');
        lista.replaceChildren();
        let total = 0;
        for (const p of productos) {
            const c = Number(carrito[p.id]) || 0;
            if (!c) continue;
            total += c * p.precio_centavos;
            const fila = el('div');
            fila.className = 'linea';
            fila.append(el('span', p.nombre + ' · ' + money(p.precio_centavos)));
            const q = el('div');
            q.className = 'cantidad';
            for (const [txt, delta] of [
                    ['−', -1],
                    [String(c), 0],
                    ['+', 1]
                ]) {
                const n = el(delta ? 'button' : 'span', txt);
                if (delta) {
                    n.type = 'button';
                    n.onclick = () => {
                        carrito[p.id] = Math.max(0, Math.min(99, c + delta));
                        sessionStorage.setItem(key, JSON.stringify(carrito));
                        pintar()
                    }
                }
                q.append(n)
            }
            fila.append(q);
            lista.append(fila)
        }
        if (!lista.children.length) lista.append(el('p', 'Tu lista está vacía. Elige productos del menú.'));
        $('#total').textContent = 'Total: ' + money(total);
        $('#espera').textContent = 'Preparación estimada: ' + Math.min(60, 10 + productos.filter(p => carrito[p.id] > 0).length * 2) + ' minutos';
        $('#mesa-label').hidden = $('#modalidad').value === 'LLEVAR'
    }
    async function mios() {
        const datos = await api('/api/pedidos/mios');
        const box = $('#mios');
        box.replaceChildren();
        for (const p of datos) {
            const d = el('div');
            d.className = 'pedido';
            d.append(el('h3', 'Pedido #' + p.id + ' · ' + p.estado), el('p', (p.modalidad === 'MESA' ? 'Mesa ' + p.mesa : 'Para llevar') + ' · ' + money(p.total_centavos)), el('p', p.articulos.map(a => a.cantidad + ' × ' + a.nombre).join(' · ')), el('small', 'Preparación orientativa: ' + p.estimado_minutos + ' min desde el envío'));
            if (p.estado === 'PAGADO') {
                d.append(el('p', 'Método registrado: ' + p.metodo_pago));
                if (!p.valorado) {
                    const sel = el('select');
                    sel.setAttribute('aria-label', 'Calificar atención');
                    sel.append(new Option('Elige tu calificación', ''));
                    for (let i = 5; i >= 1; i--) sel.append(new Option('★'.repeat(i) + ' ' + i + '/5', i));
                    const btn = el('button', 'Enviar calificación anónima');
                    btn.onclick = async () => {
                        if (!sel.value) return;
                        btn.disabled = true;
                        try {
                            await api('/api/pedidos/' + p.id + '/valoracion', {
                                puntuacion: Number(sel.value)
                            });
                            await mios()
                        } catch (e) {
                            $('#aviso').textContent = e.message;
                            btn.disabled = false
                        }
                    };
                    d.append(el('p', 'Valora la atención sin mostrar tu nombre al personal.'), sel, btn)
                } else d.append(el('p', 'Gracias por tu calificación'))
            }
            box.append(d)
        }
        if (!datos.length) box.append(el('p', 'Todavía no enviaste pedidos.'))
    }
    try {
        csrf = await api('/api/csrf');
        $('#csrf').value = csrf.token;
        productos = await api('/api/productos');
        try {
            carrito = JSON.parse(sessionStorage.getItem(key) || '{}')
        } catch {}
        pintar();
        await mios();
        setInterval(() => mios().catch(() => {}), 15000)
    } catch (e) {
        $('#aviso').textContent = e.message
    }
    $('#modalidad').onchange = pintar;
    $('#pedido').onsubmit = async e => {
        e.preventDefault();
        const b = $('#enviar');
        b.disabled = true;
        try {
            const articulos = Object.entries(carrito).filter(([id, c]) => c > 0).map(([id, c]) => ({
                producto_id: Number(id),
                cantidad: Number(c)
            }));
            const p = await api('/api/pedidos', {
                modalidad: $('#modalidad').value,
                mesa: $('#modalidad').value === 'MESA' ? Number($('#mesa').value) : null,
                articulos
            });
            sessionStorage.setItem(key, '{}');
            carrito = {};
            pintar();
            $('#aviso').textContent = 'Pedido #' + p.id + ' enviado. Estimado: ' + p.estimado_minutos + ' minutos.';
            await mios()
        } catch (e) {
            $('#aviso').textContent = e.message
        } finally {
            b.disabled = false
        }
    };
})();
