const PAGE_SIZES = [5, 10, 20, 50];

function createButton(label, disabled, onClick, title) {
  const button = document.createElement("button");
  button.type = "button";
  button.textContent = label;
  button.disabled = disabled;
  button.title = title;
  button.addEventListener("click", onClick);
  return button;
}

export function renderPagination(containerId, page, onPageChange, label) {
  const container = document.getElementById(containerId);
  if (!container) return;

  const totalPages = page.totalPaginas;
  const currentPage = page.paginaAtual;
  const totalItems = page.totalElementos;
  const pageSize = page.tamanhoPagina;

  const navigation = document.createElement("nav");
  navigation.className = "pagination-controls";
  navigation.setAttribute("aria-label", `Paginação de ${label}`);

  const summary = document.createElement("span");
  summary.className = "pagination-summary";
  summary.textContent = totalPages === 0
    ? `Nenhum registro de ${label}`
    : `Página ${currentPage + 1} de ${totalPages} · ${totalItems} registro(s)`;

  const sizeLabel = document.createElement("label");
  sizeLabel.className = "pagination-size-label";
  sizeLabel.textContent = "Registros por página";

  const sizeSelect = document.createElement("select");
  sizeSelect.className = "pagination-size-select";
  sizeSelect.setAttribute("aria-label", `Registros por página de ${label}`);

  PAGE_SIZES.forEach((size) => {
    const option = document.createElement("option");
    option.value = String(size);
    option.textContent = String(size);
    sizeSelect.append(option);
  });

  if (!PAGE_SIZES.includes(pageSize)) {
    const option = document.createElement("option");
    option.value = String(pageSize);
    option.textContent = String(pageSize);
    sizeSelect.append(option);
  }

  sizeSelect.value = String(pageSize);
  sizeSelect.addEventListener("change", () => {
    onPageChange(0, Number(sizeSelect.value));
  });

  const actions = document.createElement("div");
  actions.className = "pagination-actions";
  actions.append(
    createButton("Anterior", page.primeira || totalPages === 0, () => {
      onPageChange(currentPage - 1, pageSize);
    }, "Ir para a página anterior"),
    createButton("Próxima", page.ultima || totalPages === 0, () => {
      onPageChange(currentPage + 1, pageSize);
    }, "Ir para a próxima página")
  );

  sizeLabel.append(sizeSelect);
  navigation.append(summary, sizeLabel, actions);
  container.replaceChildren(navigation);
  container.hidden = totalItems === 0;
}
