import { apiRequest } from "../../api/api-client.js";
import { state } from "../../shared/state.js";
import { renderPagination } from "../../shared/pagination.js";
import {
  createActionButton,
  createCell,
  renderEmptyRow,
  setSelectOptions,
  showStatus
} from "../../shared/dom.js";

const FORM_ID = "filial-form";
const TABLE_BODY_ID = "filiais-tbody";
const STATUS_ID = "filial-status";
const COLUMNS = 7;

let currentPage = 0;
let pageSize = 10;

export function populateFilialPessoaOptions() {
  const companies = state.peopleOptions.filter(
    (person) => person.natureza === "JURIDICA"
  );

  setSelectOptions(
    document.getElementById("filial-pessoa-juridica"),
    "Selecione a empresa",
    companies,
    (person) => `${person.nome} (ID: ${person.id})`
  );

  setSelectOptions(
    document.getElementById("filial-filtro-pessoa"),
    "Todas as empresas",
    companies,
    (person) => person.nome
  );
}

function populateTransactionBranchOptions() {
  const select = document.getElementById("transacao-filial");
  if (!select) return;

  setSelectOptions(
    select,
    "Selecione a filial responsável",
    state.filialOptions,
    (branch) => `${branch.pessoaJuridicaNome} · ${branch.nome} — ${branch.cidade}/${branch.estado}`
  );
}

function getAddressLabel(branch) {
  return [
    `${branch.logradouro}, ${branch.numero}`,
    branch.complemento,
    branch.bairro,
    branch.cep
  ].filter(Boolean).join(" · ");
}

function renderFiliais() {
  const tbody = document.getElementById(TABLE_BODY_ID);

  if (!state.filiais.length) {
    renderEmptyRow(tbody, COLUMNS, "Nenhuma filial cadastrada.");
    return;
  }

  const rows = state.filiais.map((branch) => {
    const row = document.createElement("tr");
    row.append(
      createCell(branch.id),
      createCell(branch.nome),
      createCell(branch.pessoaJuridicaNome),
      createCell(getAddressLabel(branch)),
      createCell(branch.cidade),
      createCell(branch.estado)
    );

    const actionsCell = document.createElement("td");
    actionsCell.append(
      createActionButton("Editar", "edit-branch", branch.id),
      createActionButton("Excluir", "delete-branch", branch.id)
    );
    row.append(actionsCell);
    return row;
  });

  tbody.replaceChildren(...rows);
}

function buildFiliaisQuery(page, size) {
  const params = new URLSearchParams({
    page: String(page),
    size: String(size)
  });

  params.append("sort", "nome,asc");
  params.append("sort", "id,asc");

  const personId = document.getElementById("filial-filtro-pessoa").value;
  if (personId) params.set("pessoaJuridicaId", personId);

  return params.toString();
}

export async function loadFiliais(page = currentPage, size = pageSize) {
  const response = await apiRequest(`/filiais?${buildFiliaisQuery(page, size)}`);
  currentPage = response.paginaAtual;
  pageSize = response.tamanhoPagina;
  state.filiais = response.conteudo;

  if (
    state.filiais.length === 0 &&
    response.totalPaginas > 0 &&
    currentPage >= response.totalPaginas
  ) {
    return loadFiliais(response.totalPaginas - 1, pageSize);
  }

  renderFiliais();
  renderPagination("filiais-paginacao", response, changeFilialPage, "filiais");
  return response;
}

export async function loadFilialOptions() {
  state.filialOptions = await apiRequest("/filiais/opcoes");
  populateTransactionBranchOptions();
}

function changeFilialPage(page, size) {
  loadFiliais(page, size).catch((error) => showStatus(STATUS_ID, error.message));
}

function resetForm() {
  const form = document.getElementById(FORM_ID);
  form.reset();
  document.getElementById("filial-id").value = "";
  document.getElementById("filial-form-titulo").textContent = "Nova filial";
  form.hidden = true;
  document.getElementById("btn-cancelar-filial").hidden = true;
}

function openFilialForm(branch = null) {
  const form = document.getElementById(FORM_ID);
  form.reset();
  form.hidden = false;

  if (branch) {
    document.getElementById("filial-id").value = branch.id;
    document.getElementById("filial-pessoa-juridica").value = branch.pessoaJuridicaId;
    document.getElementById("filial-nome").value = branch.nome ?? "";
    document.getElementById("filial-logradouro").value = branch.logradouro ?? "";
    document.getElementById("filial-numero").value = branch.numero ?? "";
    document.getElementById("filial-complemento").value = branch.complemento ?? "";
    document.getElementById("filial-bairro").value = branch.bairro ?? "";
    document.getElementById("filial-cidade").value = branch.cidade ?? "";
    document.getElementById("filial-estado").value = branch.estado ?? "";
    document.getElementById("filial-cep").value = branch.cep ?? "";
    document.getElementById("filial-form-titulo").textContent = `Editar filial #${branch.id}`;
    document.getElementById("btn-cancelar-filial").hidden = false;
  } else {
    const filteredPersonId = document.getElementById("filial-filtro-pessoa").value;
    document.getElementById("filial-id").value = "";
    document.getElementById("filial-form-titulo").textContent = "Nova filial";
    document.getElementById("btn-cancelar-filial").hidden = true;
    if (filteredPersonId) {
      document.getElementById("filial-pessoa-juridica").value = filteredPersonId;
    }
  }

  document.getElementById("filial-nome").focus();
}

async function submitFilialForm(event) {
  event.preventDefault();

  const id = document.getElementById("filial-id").value;
  const payload = {
    pessoaJuridicaId: Number(document.getElementById("filial-pessoa-juridica").value),
    nome: document.getElementById("filial-nome").value.trim(),
    logradouro: document.getElementById("filial-logradouro").value.trim(),
    numero: document.getElementById("filial-numero").value.trim(),
    complemento: document.getElementById("filial-complemento").value.trim() || null,
    bairro: document.getElementById("filial-bairro").value.trim(),
    cidade: document.getElementById("filial-cidade").value.trim(),
    estado: document.getElementById("filial-estado").value.trim().toUpperCase(),
    cep: document.getElementById("filial-cep").value.trim() || null
  };

  try {
    await apiRequest(id ? `/filiais/${id}` : "/filiais", {
      method: id ? "PUT" : "POST",
      body: JSON.stringify(payload)
    });

    showStatus(STATUS_ID, id
      ? "Filial atualizada com sucesso."
      : "Filial cadastrada com sucesso.");

    resetForm();
    await Promise.all([loadFiliais(0), loadFilialOptions()]);
  } catch (error) {
    showStatus(STATUS_ID, error.message);
  }
}

async function handleFilialTableClick(event) {
  const button = event.target.closest("button[data-action]");
  if (!button) return;

  const id = Number(button.dataset.id);
  const branch = state.filiais.find((item) => Number(item.id) === id);
  if (!branch) return;

  if (button.dataset.action === "edit-branch") {
    openFilialForm(branch);
    return;
  }

  if (button.dataset.action === "delete-branch") {
    if (!window.confirm(`Excluir a filial "${branch.nome}"?`)) return;

    try {
      await apiRequest(`/filiais/${id}`, { method: "DELETE" });
      showStatus(STATUS_ID, "Filial excluída com sucesso.");
      await Promise.all([loadFiliais(), loadFilialOptions()]);
    } catch (error) {
      showStatus(STATUS_ID, error.message);
    }
  }
}

export function openFiliaisForPerson(personId) {
  const filter = document.getElementById("filial-filtro-pessoa");
  filter.value = String(personId);
  currentPage = 0;
  document.querySelector('[data-view-target="filiais"]').click();
}

export function initializeFiliais() {
  document.getElementById("btn-nova-filial")
    .addEventListener("click", () => openFilialForm());

  document.getElementById("btn-cancelar-filial")
    .addEventListener("click", resetForm);

  document.getElementById(FORM_ID)
    .addEventListener("submit", submitFilialForm);

  document.getElementById(TABLE_BODY_ID)
    .addEventListener("click", handleFilialTableClick);

  document.getElementById("filial-filtro-pessoa")
    .addEventListener("change", () => loadFiliais(0).catch((error) => showStatus(STATUS_ID, error.message)));
}
