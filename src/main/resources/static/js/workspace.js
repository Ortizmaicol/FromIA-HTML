(function() {
  console.log("🎨 Aplicación de Patronaje FormAI inicializando...");

  // 1. REFERENCIAS DEL DOM
  const canvas                = document.getElementById('lienzoPatronaje');
  const ctx                   = canvas.getContext('2d', { willReadFrequently: true });
  const wrapper               = document.getElementById('canvasWrapper');
  const toolButtons           = document.querySelectorAll('.tool-btn[data-tool]');
  const spanCoordX            = document.getElementById('coordX');
  const spanCoordY            = document.getElementById('coordY');
  const spanCoordCm           = document.getElementById('coordCm');
  const spanTool              = document.getElementById('activeTool');
  const colorDots             = document.querySelectorAll('.color-dot');
  const pickerColor           = document.getElementById('pickerColorPersonalizado');
  const selectGrosor          = document.getElementById('selectGrosor');
  const btnDeshacer           = document.getElementById('btnDeshacer');
  const btnRehacer            = document.getElementById('btnRehacer');
  const btnExportarPng        = document.getElementById('btnExportarPng');
  const btnAbrirModal         = document.getElementById('btnAbrirModalGuardar');
  const formGuardar           = document.getElementById('formGuardarPatron');
  const modalElement          = document.getElementById('modalGuardarPatron');
  const btnNuevoProyecto       = document.getElementById('btnNuevoProyecto');
  const btnAbrirModalProyectos = document.getElementById('btnAbrirModalProyectos');
  const modalProyectosElement  = document.getElementById('modalElegirProyecto');
  const btnNuevoDesdeModal     = document.getElementById('btnNuevoDesdeModal');
  const inputFiltroProyectos   = document.getElementById('filtroProyectosModal');

  // 2. CONFIGURACIÓN Y ESTADO DE DIBUJO
  const PIXELS_PER_CM = 10; // 10 px = 1 cm en escala de patronaje

  const state = {
    activeTool  : 'pen',
    isDrawing   : false,
    startX      : 0, 
    startY      : 0,
    lastX       : 0, 
    lastY       : 0,
    snapshot    : null,
    strokeColor : '#ffffff',
    strokeWidth : 2,
    eraserSize  : 24,

    // Lógica Curva Bézier Cuadrática en 3 pasos
    curveStep   : 0, // 0: reposo, 1: arrastre a fin, 2: control magnético
    curveEndX   : 0,
    curveEndY   : 0,
    curveCpX    : 0,
    curveCpY    : 0,

    // Historial para Deshacer / Rehacer
    historyStack: [],
    historyIndex: -1,
    maxHistory  : 30
  };

  // 3. HELPERS DE MODAL SEGUROS (CON O SIN BOOTSTRAP DISPONIBLE)
  function abrirModalGuardar() {
    if (window.bootstrap && bootstrap.Modal) {
      const bsModal = bootstrap.Modal.getInstance(modalElement) || new bootstrap.Modal(modalElement);
      bsModal.show();
    } else {
      modalElement.classList.add('show');
      modalElement.style.display = 'block';
      let backdrop = document.getElementById('modalCustomBackdrop');
      if (!backdrop) {
        backdrop = document.createElement('div');
        backdrop.id = 'modalCustomBackdrop';
        backdrop.className = 'modal-backdrop fade show';
        document.body.appendChild(backdrop);
      }
    }
  }

  function cerrarModalGuardar() {
    if (window.bootstrap && bootstrap.Modal) {
      const bsModal = bootstrap.Modal.getInstance(modalElement);
      if (bsModal) bsModal.hide();
    }
    modalElement.classList.remove('show');
    modalElement.style.display = 'none';
    const backdrop = document.getElementById('modalCustomBackdrop');
    if (backdrop) backdrop.remove();
  }

  function abrirModalProyectos() {
    if (window.bootstrap && bootstrap.Modal) {
      const bsModal = bootstrap.Modal.getInstance(modalProyectosElement) || new bootstrap.Modal(modalProyectosElement);
      bsModal.show();
    } else {
      modalProyectosElement.classList.add('show');
      modalProyectosElement.style.display = 'block';
      let backdrop = document.getElementById('modalCustomBackdropProyectos');
      if (!backdrop) {
        backdrop = document.createElement('div');
        backdrop.id = 'modalCustomBackdropProyectos';
        backdrop.className = 'modal-backdrop fade show';
        document.body.appendChild(backdrop);
      }
    }
  }

  function cerrarModalProyectos() {
    if (window.bootstrap && bootstrap.Modal) {
      const bsModal = bootstrap.Modal.getInstance(modalProyectosElement);
      if (bsModal) bsModal.hide();
    }
    modalProyectosElement.classList.remove('show');
    modalProyectosElement.style.display = 'none';
    const backdrop = document.getElementById('modalCustomBackdropProyectos');
    if (backdrop) backdrop.remove();
  }

  // Asignar cierre manual a botones de cerrar modal
  document.querySelectorAll('.btn-cerrar-modal').forEach(btn => {
    btn.addEventListener('click', cerrarModalGuardar);
  });

  document.querySelectorAll('.btn-cerrar-modal-proyectos').forEach(btn => {
    btn.addEventListener('click', cerrarModalProyectos);
  });

  // 4. INICIALIZACIÓN Y REDIMENSIONADO DEL CANVAS
  function initCanvas(restoreContent = true) {
    const rect = wrapper.getBoundingClientRect();
    const w = Math.floor(rect.width);
    const h = Math.floor(rect.height);

    if (canvas.width === w && canvas.height === h) return;

    let tempImgData = null;
    if (restoreContent && canvas.width > 0 && canvas.height > 0) {
      try {
        tempImgData = ctx.getImageData(0, 0, canvas.width, canvas.height);
      } catch (e) {}
    }

    canvas.width  = w;
    canvas.height = h;

    aplicarEstilosContexto();

    if (tempImgData) {
      ctx.putImageData(tempImgData, 0, 0);
    } else {
      pushHistorial();
    }
  }

  function aplicarEstilosContexto() {
    ctx.strokeStyle = state.strokeColor;
    ctx.lineWidth   = state.strokeWidth;
    ctx.lineCap     = 'round';
    ctx.lineJoin    = 'round';
  }

  function getCanvasCoords(event) {
    const rect = canvas.getBoundingClientRect();
    return {
      x: Math.round(event.clientX - rect.left),
      y: Math.round(event.clientY - rect.top)
    };
  }

  function saveSnapshot() {
    state.snapshot = ctx.getImageData(0, 0, canvas.width, canvas.height);
  }

  function restoreSnapshot() {
    if (state.snapshot) {
      ctx.putImageData(state.snapshot, 0, 0);
    }
  }

  // 5. PILA DE HISTORIAL (DESHACER / REHACER)
  function pushHistorial() {
    if (state.historyIndex < state.historyStack.length - 1) {
      state.historyStack = state.historyStack.slice(0, state.historyIndex + 1);
    }

    state.historyStack.push(ctx.getImageData(0, 0, canvas.width, canvas.height));
    if (state.historyStack.length > state.maxHistory) {
      state.historyStack.shift();
    }
    state.historyIndex = state.historyStack.length - 1;
    actualizarBotonesHistorial();
  }

  function deshacer() {
    if (state.historyIndex > 0) {
      state.historyIndex--;
      ctx.putImageData(state.historyStack[state.historyIndex], 0, 0);
      actualizarBotonesHistorial();
    }
  }

  function rehacer() {
    if (state.historyIndex < state.historyStack.length - 1) {
      state.historyIndex++;
      ctx.putImageData(state.historyStack[state.historyIndex], 0, 0);
      actualizarBotonesHistorial();
    }
  }

  function actualizarBotonesHistorial() {
    btnDeshacer.style.opacity = state.historyIndex > 0 ? '1' : '0.4';
    btnRehacer.style.opacity = state.historyIndex < state.historyStack.length - 1 ? '1' : '0.4';
  }

  // 6. EVENTOS DE RATÓN (MOUSE DOWN, MOVE, UP)
  function onMouseDown(e) {
    const { x, y } = getCanvasCoords(e);

    // Herramienta Texto
    if (state.activeTool === 'text') {
      e.preventDefault();
      crearInputTextoFlotante(e, x, y);
      return;
    }

    // Herramienta Curva Bézier
    if (state.activeTool === 'curve') {
      if (state.curveStep === 0) {
        state.startX    = x;
        state.startY    = y;
        state.isDrawing = true;
        saveSnapshot();
        state.curveStep = 1;
      } else if (state.curveStep === 2) {
        restoreSnapshot();
        ctx.beginPath();
        ctx.moveTo(state.startX, state.startY);
        ctx.quadraticCurveTo(state.curveCpX, state.curveCpY, state.curveEndX, state.curveEndY);
        ctx.stroke();

        state.curveStep = 0;
        state.snapshot  = null;
        pushHistorial();
      }
      return;
    }

    state.isDrawing = true;
    state.startX = x;
    state.startY = y;
    state.lastX  = x;
    state.lastY  = y;

    if (['line', 'rect', 'ellipse'].includes(state.activeTool)) {
      saveSnapshot();
    }

    if (state.activeTool === 'pen') {
      ctx.beginPath();
      ctx.moveTo(x, y);
    }
  }

  function onMouseMove(e) {
    const { x, y } = getCanvasCoords(e);

    // Actualizar coordenadas en barra inferior
    spanCoordX.textContent  = x;
    spanCoordY.textContent  = y;
    spanCoordCm.textContent = `${(x / PIXELS_PER_CM).toFixed(1)}, ${(y / PIXELS_PER_CM).toFixed(1)}`;

    // Curva Bézier en paso 2 (control dinámico con cursor libre)
    if (state.activeTool === 'curve' && state.curveStep === 2) {
      state.curveCpX = x;
      state.curveCpY = y;
      drawCurvePreview();
      return;
    }

    if (!state.isDrawing) return;

    // Curva Bézier en paso 1 (arrastre hasta punto final)
    if (state.activeTool === 'curve' && state.curveStep === 1) {
      restoreSnapshot();
      ctx.beginPath();
      ctx.moveTo(state.startX, state.startY);
      ctx.lineTo(x, y);
      ctx.stroke();
      return;
    }

    // Renderizado según herramienta activa
    switch (state.activeTool) {
      case 'pen':     drawPen(x, y); break;
      case 'line':    drawLine(x, y, e.shiftKey); break;
      case 'rect':    drawRect(x, y); break;
      case 'ellipse': drawEllipse(x, y); break;
      case 'eraser':  drawEraser(x, y); break;
    }
  }

  function onMouseUp(e) {
    if (state.activeTool === 'curve' && state.curveStep === 1) {
      const { x, y } = getCanvasCoords(e);
      state.curveEndX = x;
      state.curveEndY = y;
      state.curveCpX  = (state.startX + x) / 2;
      state.curveCpY  = (state.startY + y) / 2;
      state.isDrawing = false;
      state.curveStep = 2;
      saveSnapshot();
      return;
    }

    if (!state.isDrawing) return;

    state.isDrawing = false;
    state.snapshot  = null;

    if (state.activeTool === 'pen' || state.activeTool === 'eraser') {
      ctx.closePath();
    }

    pushHistorial();
  }

  // 7. FUNCIONES DE DIBUJO ESPECÍFICAS
  function drawPen(x, y) {
    ctx.lineTo(x, y);
    ctx.stroke();
    state.lastX = x;
    state.lastY = y;
  }

  function drawLine(x, y, ortho = false) {
    if (ortho) {
      const snapped = snapOrtho(state.startX, state.startY, x, y);
      x = snapped.x;
      y = snapped.y;
    }

    restoreSnapshot();
    ctx.beginPath();
    ctx.moveTo(state.startX, state.startY);
    ctx.lineTo(x, y);
    ctx.stroke();

    // Medición flotante en centímetros
    const dx = x - state.startX;
    const dy = y - state.startY;
    const distPx = Math.hypot(dx, dy);

    if (distPx >= 6) {
      const distCm = (distPx / PIXELS_PER_CM).toFixed(1);
      const midX   = (state.startX + x) / 2;
      const midY   = (state.startY + y) / 2;

      ctx.save();
      ctx.font         = 'bold 12px Montserrat, sans-serif';
      ctx.textAlign    = 'center';
      ctx.textBaseline = 'bottom';

      const label = `${distCm} cm`;
      const textW = ctx.measureText(label).width + 12;
      const textH = 20;

      ctx.fillStyle = 'rgba(10, 6, 25, 0.85)';
      ctx.fillRect(midX - textW / 2, midY - textH - 2, textW, textH);
      ctx.strokeStyle = 'rgba(124, 58, 237, 0.6)';
      ctx.strokeRect(midX - textW / 2, midY - textH - 2, textW, textH);

      ctx.fillStyle = '#00f2fe';
      ctx.fillText(label, midX, midY - 4);
      ctx.restore();
    }
  }

  function drawRect(x, y) {
    restoreSnapshot();
    ctx.beginPath();
    ctx.strokeRect(state.startX, state.startY, x - state.startX, y - state.startY);
  }

  function drawEllipse(x, y) {
    restoreSnapshot();
    const cx = (state.startX + x) / 2;
    const cy = (state.startY + y) / 2;
    const rx = Math.abs(x - state.startX) / 2;
    const ry = Math.abs(y - state.startY) / 2;
    if (rx < 1 || ry < 1) return;
    ctx.beginPath();
    ctx.ellipse(cx, cy, rx, ry, 0, 0, Math.PI * 2);
    ctx.stroke();
  }

  function drawEraser(x, y) {
    const half = state.eraserSize / 2;
    ctx.clearRect(x - half, y - half, state.eraserSize, state.eraserSize);
  }

  function clearCanvas() {
    if (typeof Swal !== 'undefined') {
      Swal.fire({
        title: '¿Limpiar todo el lienzo?',
        text: 'Se borrará el dibujo actual. Podrás deshacerlo con Ctrl+Z.',
        icon: 'warning',
        showCancelButton: true,
        confirmButtonColor: '#ef4444',
        cancelButtonColor: '#4b5563',
        confirmButtonText: 'Sí, limpiar',
        cancelButtonText: 'Cancelar',
        background: '#0f0a21',
        color: '#ffffff'
      }).then((result) => {
        if (result.isConfirmed) {
          ctx.clearRect(0, 0, canvas.width, canvas.height);
          pushHistorial();
        }
      });
    } else {
      if (confirm('¿Limpiar todo el lienzo? Se borrará el dibujo actual.')) {
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        pushHistorial();
      }
    }
  }

  function snapOrtho(x0, y0, x, y) {
    const dx = x - x0;
    const dy = y - y0;
    const dist = Math.hypot(dx, dy);
    const angleDeg = Math.atan2(dy, dx) * (180 / Math.PI);
    const snappedDeg = Math.round(angleDeg / 45) * 45;
    const snappedRad = snappedDeg * (Math.PI / 180);
    return {
      x: Math.round(x0 + dist * Math.cos(snappedRad)),
      y: Math.round(y0 + dist * Math.sin(snappedRad))
    };
  }

  function drawCurvePreview() {
    restoreSnapshot();

    ctx.beginPath();
    ctx.moveTo(state.startX, state.startY);
    ctx.quadraticCurveTo(state.curveCpX, state.curveCpY, state.curveEndX, state.curveEndY);
    ctx.stroke();

    ctx.save();
    ctx.setLineDash([4, 4]);
    ctx.strokeStyle = 'rgba(0, 242, 254, 0.5)';
    ctx.lineWidth   = 1;

    ctx.beginPath();
    ctx.moveTo(state.startX, state.startY);
    ctx.lineTo(state.curveCpX, state.curveCpY);
    ctx.lineTo(state.curveEndX, state.curveEndY);
    ctx.stroke();

    ctx.setLineDash([]);

    ctx.beginPath();
    ctx.arc(state.curveCpX, state.curveCpY, 5, 0, Math.PI * 2);
    ctx.fillStyle   = '#00f2fe';
    ctx.fill();
    ctx.strokeStyle = '#ffffff';
    ctx.lineWidth   = 1.5;
    ctx.stroke();

    ctx.restore();
  }

  function crearInputTextoFlotante(e, canvasX, canvasY) {
    const wrapperRect = wrapper.getBoundingClientRect();
    const inputLeft   = e.clientX - wrapperRect.left;
    const inputTop    = e.clientY - wrapperRect.top;

    const textInput = document.createElement('input');
    textInput.type  = 'text';
    Object.assign(textInput.style, {
      position     : 'absolute',
      left         : `${inputLeft}px`,
      top          : `${inputTop}px`,
      minWidth     : '140px',
      background   : '#120b29',
      color        : state.strokeColor,
      border       : 'none',
      borderBottom : '2px solid #7c3aed',
      outline      : 'none',
      fontSize     : '15px',
      fontFamily   : 'Montserrat, sans-serif',
      fontWeight   : '700',
      padding      : '2px 6px',
      zIndex       : '50',
      caretColor   : '#00f2fe'
    });

    wrapper.appendChild(textInput);
    setTimeout(() => textInput.focus(), 20);

    let committed = false;
    function commitText() {
      if (committed) return;
      committed = true;

      const texto = textInput.value.trim();
      if (texto !== '') {
        ctx.save();
        ctx.font         = 'bold 15px Montserrat, sans-serif';
        ctx.fillStyle    = state.strokeColor;
        ctx.textBaseline = 'top';
        ctx.fillText(texto, canvasX, canvasY);
        ctx.restore();
        pushHistorial();
      }

      if (textInput.parentNode) {
        textInput.parentNode.removeChild(textInput);
      }
    }

    textInput.addEventListener('keydown', (ev) => {
      if (ev.key === 'Enter') {
        ev.preventDefault();
        commitText();
      }
      if (ev.key === 'Escape') {
        committed = true;
        if (textInput.parentNode) textInput.parentNode.removeChild(textInput);
      }
    });

    textInput.addEventListener('blur', commitText);
  }

  // 8. CONTROLADORES DE HERRAMIENTA
  function setActiveTool(toolName) {
    if (toolName === 'clear') {
      clearCanvas();
      return;
    }

    if (state.activeTool === 'curve' && state.curveStep !== 0) {
      restoreSnapshot();
      state.curveStep = 0;
      state.isDrawing = false;
      state.snapshot  = null;
    }

    state.activeTool = toolName;

    toolButtons.forEach(btn => {
      const isActive = btn.dataset.tool === toolName;
      btn.classList.toggle('active', isActive);
      btn.setAttribute('aria-pressed', isActive ? 'true' : 'false');
    });

    const toolNames = {
      pen     : 'Pluma',
      line    : 'Línea recta (Shift 45°)',
      rect    : 'Rectángulo',
      ellipse : 'Elipse / Círculo',
      curve   : 'Curva Bézier',
      text    : 'Texto / Rotulación',
      select  : 'Seleccionar',
      eraser  : 'Borrador'
    };
    spanTool.textContent = toolNames[toolName] || toolName;

    canvas.className    = toolName === 'eraser' ? 'eraser-cursor' : '';
    canvas.style.cursor = toolName === 'select' ? 'default' :
                          toolName === 'text'   ? 'text' :
                          toolName === 'eraser' ? '' : 'crosshair';
  }

  // 9. SELECTORES DE COLOR Y GROSOR
  colorDots.forEach(dot => {
    dot.addEventListener('click', () => {
      colorDots.forEach(d => d.classList.remove('active'));
      dot.classList.add('active');
      state.strokeColor = dot.dataset.color;
      pickerColor.value = state.strokeColor;
      aplicarEstilosContexto();
    });
  });

  pickerColor.addEventListener('input', (e) => {
    colorDots.forEach(d => d.classList.remove('active'));
    state.strokeColor = e.target.value;
    aplicarEstilosContexto();
  });

  selectGrosor.addEventListener('change', (e) => {
    state.strokeWidth = parseInt(e.target.value, 10);
    aplicarEstilosContexto();
  });

  // 10. EXPORTAR IMAGEN PNG
  btnExportarPng.addEventListener('click', () => {
    const enlace = document.createElement('a');
    enlace.download = `patron_formai_${Date.now()}.png`;
    enlace.href = canvas.toDataURL('image/png');
    enlace.click();
  });

  // 11. GUARDAR EN LA BASE DE DATOS MEDIANTE AJAX
  btnAbrirModal.addEventListener('click', () => {
    const dataUrl = canvas.toDataURL('image/png');
    document.getElementById('guardarImagenBase64').value = dataUrl;

    const specJson = JSON.stringify({
      software: 'FormAI Pattern Studio',
      version: '1.0',
      ancho_px: canvas.width,
      alto_px: canvas.height,
      escala_cm: PIXELS_PER_CM,
      fecha: new Date().toISOString()
    });
    document.getElementById('guardarArchivoJson').value = specJson;

    abrirModalGuardar();
  });

  formGuardar.addEventListener('submit', async (e) => {
    e.preventDefault();

    const btnSubmit = document.getElementById('btnSubmitGuardar');
    btnSubmit.disabled = true;
    btnSubmit.innerHTML = '<span class="spinner-border spinner-border-sm me-1" role="status"></span> Guardando...';

    const checkNuevo = document.getElementById('checkGuardarComoNuevo');
    if (checkNuevo && checkNuevo.checked) {
      document.getElementById('guardarIdPatron').value = '0';
    }

    const formData = new FormData(formGuardar);

    try {
      const response = await fetch('/cliente/workspace/guardar', {
        method: 'POST',
        body: formData,
        headers: {
          'X-Requested-With': 'XMLHttpRequest'
        }
      });

      const rawText = await response.text();
      let res;
      try {
        res = JSON.parse(rawText);
      } catch (parseErr) {
        console.error("Respuesta cruda del servidor:", rawText);
        throw new Error("Respuesta no válida del servidor. Por favor intenta de nuevo.");
      }

      if (res.ok) {
        cerrarModalGuardar();
        document.getElementById('lblNombrePatron').textContent = document.getElementById('guardarNombre').value;
        if (res.id_patron) {
          document.getElementById('guardarIdPatron').value = res.id_patron;
          document.getElementById('lblBadgeEstado').textContent = `Proyecto #${res.id_patron}`;
        }

        if (typeof Swal !== 'undefined') {
          Swal.fire({
            icon: 'success',
            title: '¡Guardado con éxito!',
            text: res.mensaje || 'Tu patrón ha sido guardado en tus proyectos.',
            background: '#0f0a21',
            color: '#ffffff',
            confirmButtonColor: '#7c3aed'
          });
        } else {
          alert('¡Guardado con éxito! ' + (res.mensaje || ''));
        }
      } else {
        throw new Error(res.mensaje || 'Error al guardar el proyecto');
      }
    } catch (err) {
      if (typeof Swal !== 'undefined') {
        Swal.fire({
          icon: 'error',
          title: 'No se pudo guardar',
          text: err.message || 'Ocurrió un inconveniente al guardar. Por favor intenta de nuevo.',
          background: '#0f0a21',
          color: '#ffffff',
          confirmButtonColor: '#ef4444'
        });
      } else {
        alert('Error: ' + (err.message || 'No se pudo guardar'));
      }
    } finally {
      btnSubmit.disabled = false;
      btnSubmit.innerHTML = '<i class="bi bi-check-circle-fill me-1"></i> Confirmar y Guardar';
    }
  });

  // 12. CARGA DE IMAGEN PREVIA (SI SE ABRE UN PROYECTO EXISTENTE)
  const urlImagenInicial = canvas.getAttribute('data-imagen-inicial') || '';
  if (urlImagenInicial !== "") {
    const imgPrevia = new Image();
    imgPrevia.crossOrigin = 'anonymous';
    imgPrevia.onload = () => {
      ctx.drawImage(imgPrevia, 0, 0);
      pushHistorial();
    };
    imgPrevia.src = urlImagenInicial;
  }

  // 13. FUNCIONES DE GESTIÓN DE PROYECTOS (NUEVO Y ABRIR)
  function iniciarNuevoProyecto() {
    const accionReiniciar = () => {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      state.historyStack = [];
      state.historyIndex = -1;
      pushHistorial();

      document.getElementById('lblNombrePatron').textContent = 'Patrón sin título';
      document.getElementById('lblBadgeEstado').textContent = 'Nuevo Proyecto';
      document.getElementById('guardarIdPatron').value = '0';
      document.getElementById('guardarNombre').value = 'Mi Nuevo Patrón';
      document.getElementById('guardarTipo').value = 'patronaje';
      document.getElementById('guardarDesc').value = '';

      const checkNuevo = document.getElementById('checkGuardarComoNuevo');
      if (checkNuevo) {
        checkNuevo.checked = false;
        const contenedor = checkNuevo.closest('.form-check');
        if (contenedor) contenedor.classList.add('d-none');
      }

      window.history.replaceState({}, document.title, '/cliente/workspace');

      if (typeof Swal !== 'undefined') {
        Swal.fire({
          icon: 'success',
          title: 'Lienzo en Blanco',
          text: 'Comienza tu nuevo patrón y guárdalo cuando lo desees.',
          timer: 1600,
          showConfirmButton: false,
          background: '#0f0a21',
          color: '#ffffff'
        });
      }
    };

    if (state.historyIndex > 0) {
      if (typeof Swal !== 'undefined') {
        Swal.fire({
          title: '¿Iniciar un nuevo proyecto?',
          text: 'Se reiniciará el lienzo para crear un patrón desde cero. Asegúrate de guardar los cambios actuales.',
          icon: 'question',
          showCancelButton: true,
          confirmButtonColor: '#7c3aed',
          cancelButtonColor: '#4b5563',
          confirmButtonText: 'Sí, crear nuevo',
          cancelButtonText: 'Cancelar',
          background: '#0f0a21',
          color: '#ffffff'
        }).then((result) => {
          if (result.isConfirmed) accionReiniciar();
        });
      } else {
        if (confirm('¿Iniciar un nuevo proyecto? Se reiniciará el lienzo actual.')) {
          accionReiniciar();
        }
      }
    } else {
      accionReiniciar();
    }
  }

  // 14. REGISTRO DE LISTENERS DE BOTONES Y CANVAS
  btnNuevoProyecto.addEventListener('click', (e) => {
    e.preventDefault();
    iniciarNuevoProyecto();
  });

  btnAbrirModalProyectos.addEventListener('click', (e) => {
    e.preventDefault();
    abrirModalProyectos();
  });

  if (btnNuevoDesdeModal) {
    btnNuevoDesdeModal.addEventListener('click', (e) => {
      e.preventDefault();
      cerrarModalProyectos();
      iniciarNuevoProyecto();
    });
  }

  // Buscador de proyectos en tiempo real dentro del modal
  if (inputFiltroProyectos) {
    inputFiltroProyectos.addEventListener('input', (e) => {
      const q = e.target.value.toLowerCase().trim();
      const items = document.querySelectorAll('.item-proyecto-modal');
      let encontrados = 0;
      items.forEach(item => {
        const nomb = item.getAttribute('data-nombre') || '';
        const tipo = item.getAttribute('data-tipo') || '';
        const visible = nomb.includes(q) || tipo.includes(q);
        item.style.display = visible ? 'block' : 'none';
        if (visible) encontrados++;
      });
      const noRes = document.getElementById('noResultadosFiltro');
      if (noRes) noRes.classList.toggle('d-none', encontrados > 0);
    });
  }

  // Abrir proyecto existente seleccionado en el modal
  document.querySelectorAll('.btn-cargar-proyecto').forEach(btn => {
    btn.addEventListener('click', (e) => {
      e.preventDefault();
      const id = btn.getAttribute('data-id');
      const nomb = btn.getAttribute('data-nombre') || 'Proyecto';
      if (!id) return;

      const cargar = () => {
        window.location.href = `/cliente/workspace?id_patron=${id}`;
      };

      if (state.historyIndex > 0) {
        if (typeof Swal !== 'undefined') {
          Swal.fire({
            title: `¿Abrir "${nomb}"?`,
            text: 'Se reemplazará el lienzo con el proyecto seleccionado. Recuerda guardar tus cambios actuales.',
            icon: 'warning',
            showCancelButton: true,
            confirmButtonColor: '#7c3aed',
            cancelButtonColor: '#4b5563',
            confirmButtonText: 'Sí, abrir proyecto',
            cancelButtonText: 'Cancelar',
            background: '#0f0a21',
            color: '#ffffff'
          }).then((res) => {
            if (res.isConfirmed) cargar();
          });
        } else {
          if (confirm(`¿Abrir "${nomb}"? Se reemplazará el lienzo con el proyecto seleccionado.`)) {
            cargar();
          }
        }
      } else {
        cargar();
      }
    });
  });

  canvas.addEventListener('mousedown', onMouseDown);
  canvas.addEventListener('mousemove', onMouseMove);
  canvas.addEventListener('mouseup', onMouseUp);
  canvas.addEventListener('mouseleave', onMouseUp);

  toolButtons.forEach(btn => {
    btn.addEventListener('click', (e) => {
      e.preventDefault();
      const toolName = btn.getAttribute('data-tool');
      if (toolName) setActiveTool(toolName);
    });
  });

  btnDeshacer.addEventListener('click', (e) => {
    e.preventDefault();
    deshacer();
  });

  btnRehacer.addEventListener('click', (e) => {
    e.preventDefault();
    rehacer();
  });

  // Atajos de teclado
  window.addEventListener('keydown', (e) => {
    if (['INPUT', 'TEXTAREA', 'SELECT'].includes(document.activeElement.tagName)) return;

    if (e.ctrlKey && e.key.toLowerCase() === 'z') {
      e.preventDefault();
      if (e.shiftKey) rehacer(); else deshacer();
    } else if (e.ctrlKey && e.key.toLowerCase() === 'y') {
      e.preventDefault();
      rehacer();
    } else if (e.key.toLowerCase() === 'p') {
      setActiveTool('pen');
    } else if (e.key.toLowerCase() === 'l') {
      setActiveTool('line');
    } else if (e.key.toLowerCase() === 'r') {
      setActiveTool('rect');
    } else if (e.key.toLowerCase() === 'o') {
      setActiveTool('ellipse');
    } else if (e.key.toLowerCase() === 'c') {
      setActiveTool('curve');
    } else if (e.key.toLowerCase() === 't') {
      setActiveTool('text');
    } else if (e.key.toLowerCase() === 'e') {
      setActiveTool('eraser');
    }
  });

  // 15. ADAPTACIÓN AL TAMAÑO DE PANTALLA
  const resizeObserver = new ResizeObserver(() => initCanvas(true));
  resizeObserver.observe(wrapper);

  initCanvas(false);
  console.log("✅ Aplicación de Patronaje FormAI lista para interactuar.");
})();