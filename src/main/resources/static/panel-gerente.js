(async () => {
    const $ = selector => document.querySelector(selector);
    const bs = centavos => new Intl.NumberFormat('es-BO', {
        minimumFractionDigits: 2
    }).format(Number(centavos) / 100) + ' Bs';
    let csrf;
    const crear = (tag, texto) => {
        const n = document.createElement(tag);
        if (texto !== undefined) n.textContent = texto;
        return n;
    };

    async function api(url, datos, method = 'GET') {
        const opciones = {
            method,
            cache: 'no-store'
        };
        if (datos !== undefined) {
            opciones.headers = {
                'Content-Type': 'application/json',
                [csrf.headerName]: csrf.token
            };
            opciones.body = JSON.stringify(datos);
        }
        const r = await fetch(url, opciones);
        if (r.status === 401) {
            location.href = '/ingreso.html';
            throw Error('Inicia sesión nuevamente');
        }
        const contenido = await r.json().catch(() => ({}));
        if (!r.ok) throw Error(contenido.message || contenido.error || 'No se pudo completar la operación');
        return contenido;
    }

    function selector(opciones, valor) {
        const n = crear('select');
        opciones.forEach(([v, texto]) => n.add(new Option(texto, v)));
        n.value = valor || '';
        return n;
    }

    async function indicadores() {
        const d = await api('/api/gerente/indicadores?periodo=' + $('#periodo').value);
        for (const periodo of ['DIA', 'SEMANA', 'MES']) {
            const id = periodo.toLowerCase();
            $('#' + id).textContent = bs(d[periodo].ingresos);
            $('#' + id + '-cantidad').textContent = d[periodo].compras + ' compra(s) registrada(s)';
        }
        const ranking = $('#ranking');
        ranking.replaceChildren();
        const maximo = Math.max(1, ...d.productos.map(p => Number(p.unidades)));
        d.productos.forEach((p, i) => {
            const fila = crear('div');
            fila.className = 'ranking-fila';
            const texto = crear('div');
            texto.append(crear('strong', (i + 1) + '. ' + p.nombre), crear('small', p.unidades + ' unidades · ' + bs(p.ingresos)));
            const fondo = crear('div');
            fondo.className = 'ranking-fondo';
            const barra = crear('div');
            barra.style.width = (Number(p.unidades) / maximo * 100) + '%';
            fondo.append(barra);
            fila.append(texto, fondo);
            ranking.append(fila);
        });
        if (!d.productos.length) ranking.append(crear('p', 'Todavía no hay ventas en este período.'));
    }

    async function equipo() {
        const d = await api('/api/gerente/resumen');
        const tbody = $('#empleados');
        tbody.replaceChildren();
        d.empleados.forEach(e => {
            const tr = crear('tr');
            [e.nombre, e.cargo, bs(e.salario_centavos)].forEach(v => tr.append(crear('td', v)));
            const tdTurno = crear('td');
            const turno = selector([
                ['', 'Sin asignar'],
                ['DIA', 'Mañana'],
                ['TARDE', 'Tarde'],
                ['NOCHE', 'Noche']
            ], e.turno);
            turno.setAttribute('aria-label', 'Turno de ' + e.nombre);
            const aviso = crear('small');
            tdTurno.append(turno, aviso);
            turno.onchange = async () => {
                turno.disabled = true;
                try {
                    if (!turno.value) throw Error('Elige un turno');
                    await api('/api/gerente/empleados/' + e.id + '/turno', {
                        turno: turno.value
                    }, 'PUT');
                    e.turno = turno.value;
                    aviso.textContent = 'Guardado';
                } catch (err) {
                    turno.value = e.turno || '';
                    aviso.textContent = err.message;
                } finally {
                    turno.disabled = false;
                }
            };
            tr.append(tdTurno);
            const tdHorario = crear('td');
            const horario = crear('div');
            horario.className = 'horario-control';
            const inicio = crear('input'),
                fin = crear('input');
            inicio.type = fin.type = 'time';
            inicio.value = e.hora_inicio || '';
            fin.value = e.hora_fin || '';
            inicio.setAttribute('aria-label', 'Entrada de ' + e.nombre);
            fin.setAttribute('aria-label', 'Salida de ' + e.nombre);
            const guardar = crear('button', 'Guardar'),
                quitar = crear('button', 'Quitar'),
                estado = crear('small');
            guardar.type = quitar.type = 'button';
            async function enviar(limpiar) {
                guardar.disabled = quitar.disabled = true;
                try {
                    if (!limpiar && (!inicio.value || !fin.value || inicio.value === fin.value)) throw Error('Ingresa horas distintas');
                    await api('/api/gerente/empleados/' + e.id + '/horario', limpiar ? {
                        inicio: null,
                        fin: null
                    } : {
                        inicio: inicio.value,
                        fin: fin.value
                    }, 'PUT');
                    if (limpiar) {
                        inicio.value = '';
                        fin.value = '';
                    }
                    estado.textContent = limpiar ? 'Horario quitado' : 'Horario guardado';
                } catch (err) {
                    estado.textContent = err.message;
                } finally {
                    guardar.disabled = quitar.disabled = false;
                }
            }
            guardar.onclick = () => enviar(false);
            quitar.onclick = () => enviar(true);
            horario.append(inicio, crear('span', 'a'), fin, guardar, quitar, estado);
            tdHorario.append(horario);
            tr.append(tdHorario);
            tr.append(crear('td', Number(e.calificaciones) ? '★ ' + Number(e.promedio).toFixed(1) + '/5 · ' + e.calificaciones + ' valoración(es)' : 'Sin calificaciones'));
            tbody.append(tr);
        });
        if (!d.empleados.length) {
            const tr = crear('tr'),
                td = crear('td', 'Registra al primer empleado con el formulario de abajo.');
            td.colSpan = 6;
            tr.append(td);
            tbody.append(tr);
        }
    }

    async function cuentas() {
        const lista = await api('/api/gerente/cuentas');
        const tbody = $('#cuentas');
        tbody.replaceChildren();
        lista.forEach(c => {
            const tr = crear('tr');
            tr.append(crear('td', c.nombre), crear('td', c.correo));
            const td = crear('td');
            const rol = selector([
                ['CLIENTE', 'Cliente'],
                ['EMPLEADO', 'Empleado'],
                ['GERENTE', 'Gerente']
            ], c.rol);
            rol.setAttribute('aria-label', 'Rol de ' + c.nombre);
            td.append(rol);
            tr.append(td, crear('td', c.activo ? 'Activa' : 'Inactiva'));
            const accion = crear('td'),
                boton = crear('button', 'Guardar rol'),
                mensaje = crear('small');
            boton.onclick = async () => {
                boton.disabled = true;
                try {
                    const d = await api('/api/gerente/cuentas/' + c.id + '/rol', {
                        rol: rol.value
                    }, 'PUT');
                    mensaje.textContent = d.mensaje;
                    c.rol = rol.value;
                } catch (err) {
                    mensaje.textContent = err.message;
                    rol.value = c.rol;
                } finally {
                    boton.disabled = false;
                }
            };
            accion.append(boton, mensaje);
            tr.append(accion);
            tbody.append(tr);
        });
    }

    async function actualizar() {
        $('#refrescar').disabled = true;
        $('#aviso').textContent = '';
        try {
            await indicadores();
            await equipo();
            await cuentas();
        } catch (err) {
            $('#aviso').textContent = err.message;
        } finally {
            $('#refrescar').disabled = false;
        }
    }
    $('#nuevo-empleado').onsubmit = async evento => {
        evento.preventDefault();
        const form = evento.currentTarget,
            boton = form.querySelector('button');
        boton.disabled = true;
        try {
            const datos = Object.fromEntries(new FormData(form));
            datos.salario = Number(datos.salario);
            const resultado = await api('/api/gerente/empleados', datos, 'POST');
            form.reset();
            $('#registro-aviso').textContent = resultado.mensaje;
            await equipo();
            await cuentas();
        } catch (err) {
            $('#registro-aviso').textContent = err.message;
        } finally {
            boton.disabled = false;
        }
    };
    $('#refrescar').onclick = actualizar;
    $('#periodo').onchange = () => indicadores().catch(err => $('#aviso').textContent = err.message);
    try {
        csrf = await api('/api/csrf');
        $('#csrf').value = csrf.token;
        await actualizar();
    } catch (err) {
        $('#aviso').textContent = err.message;
    }
})();
