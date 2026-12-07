import { apiRequest } from "../../api/api-client.js";
import { state } from "../../shared/state.js";
import { renderPagination } from "../../shared/pagination.js";
import { openFiliaisForPerson } from "../filiais/filiais.js";
import {
  createActionButton,
  createCell,
  renderEmptyRow,
  setSelectOptions,
  showStatus
} from "../../shared/dom.js";

const FORM_ID = "pessoa-form";
const ID_INPUT_ID = "pessoa-id";
const NAME_INPUT_ID = "pessoa-nome";
const CONTACT_INPUT_ID = "pessoa-contato";
const NATUREZA_INPUT_ID = "pessoa-natureza";
const CANCEL_BUTTON_ID = "btn-cancelar-pessoa";
const STATUS_ID = "pessoa-status";
const TABLE_BODY_ID = "pessoas-tbody";

let currentPage = 0;
let pageSize = 10;

function getNaturezaLabel(natureza) {
  const labels = {
    FISICA: "Pessoa física",
    JURIDICA: "Pessoa jurídica"
  };

  return labels[natureza] ?? natureza ?? "—";
}

function populateTransactionSelects() {
  const getLabel = (person) => `${person.nome} (ID: ${person.id})`;

  setSelectOptions(
    document.getElementById("transacao-cliente"),
    "Selecione um cliente",
    state.peopleOptions,
    getLabel
  );

  setSelectOptions(
    document.getElementById("transacao-vendedor"),
    "Selecione um vendedor",
    state.peopleOptions,
    getLabel
  );
}

function renderPeople() {
  const tbody = document.getElementById(TABLE_BODY_ID);

  if (!state.people.length) {
    renderEmptyRow(tbody, 5, "Nenhuma pessoa cadastrada.");
    return;
  }

  const rows = state.people.map((person) => {
    const row = document.createElement("tr");
    row.append(
      createCell(person.id),
      createCell(person.nome),
      createCell(person.contato || "—"),
      createCell(getNaturezaLabel(person.natureza))
    );

    const actionsCell = document.createElement("td");
    actionsCell.append(
      createActionButton("Editar", "edit-person", person.id),
      ...(person.natureza === "JURIDICA"
        ? [createActionButton("Filiais", "manage-branches", person.id)]
        : []),
      createActionButton("Excluir", "delete-person", person.id)
    );
    row.append(actionsCell);
    return row;
  });

  tbody.replaceChildren(...rows);
}

export async function loadPeople(page = currentPage, size = pageSize) {
  const params = new URLSearchParams({
    page: String(page),
    size: String(size),
  });
  params.append("sort", "nome,asc");
  params.append("sort", "id,asc");

  const response = await apiRequest(`/pessoas?${params.toString()}`);
  currentPage = response.paginaAtual;
  pageSize = response.tamanhoPagina;
  state.people = response.conteudo;

  if (!state.people.length && response.totalPaginas > 0 && currentPage >= response.totalPaginas) {
    return loadPeople(response.totalPaginas - 1, pageSize);
  }

  renderPeople();
  renderPagination("pessoas-paginacao", response, changePeoplePage, "pessoas");
  return response;
}

export async function loadPeopleOptions() {
  state.peopleOptions = await apiRequest("/pessoas/opcoes");
  populateTransactionSelects();
}

function changePeoplePage(page, size) {
  loadPeople(page, size).catch((error) => showStatus(STATUS_ID, error.message));
}

function resetForm() {
  document.getElementById(FORM_ID).reset();
  document.getElementById(ID_INPUT_ID).value = "";
  document.getElementById("pessoa-form-titulo").textContent = "Nova pessoa";
  document.getElementById(FORM_ID).hidden = true;
  document.getElementById(CANCEL_BUTTON_ID).hidden = true;
}

function openPersonForm(person = null) {
  const form = document.getElementById(FORM_ID);
  form.reset();
  form.hidden = false;

  if (person) {
    document.getElementById(ID_INPUT_ID).value = person.id;
    document.getElementById(NAME_INPUT_ID).value = person.nome ?? "";
    document.getElementById(CONTACT_INPUT_ID).value = person.contato ?? "";
    document.getElementById(NATUREZA_INPUT_ID).value = person.natureza ?? "";
    document.getElementById("pessoa-form-titulo").textContent = `Editar pessoa #${person.id}`;
    document.getElementById(CANCEL_BUTTON_ID).hidden = false;
  } else {
    document.getElementById(ID_INPUT_ID).value = "";
    document.getElementById("pessoa-form-titulo").textContent = "Nova pessoa";
    document.getElementById(CANCEL_BUTTON_ID).hidden = true;
  }

  document.getElementById(NAME_INPUT_ID).focus();
}

async function submitPersonForm(event) {
  event.preventDefault();

  const id = document.getElementById(ID_INPUT_ID).value;
  const payload = {
    nome: document.getElementById(NAME_INPUT_ID).value.trim(),
    contato: document.getElementById(CONTACT_INPUT_ID).value.trim() || null,
    natureza: document.getElementById(NATUREZA_INPUT_ID).value
  };

  try {
    await apiRequest(id ? `/pessoas/${id}` : "/pessoas", {
      method: id ? "PUT" : "POST",
      body: JSON.stringify(payload)
    });

    showStatus(STATUS_ID, id
      ? "Pessoa atualizada com sucesso."
      : "Pessoa cadastrada com sucesso.");

    resetForm();
    await Promise.all([loadPeople(0), loadPeopleOptions()]);
  } catch (error) {
    showStatus(STATUS_ID, error.message);
  }
}

async function handlePeopleTableClick(event) {
  const button = event.target.closest("button[data-action]");
  if (!button) return;

  const id = Number(button.dataset.id);
  const person = state.people.find((item) => Number(item.id) === id);
  if (!person) return;

  if (button.dataset.action === "manage-branches") {
    openFiliaisForPerson(id);
    return;
  }

  if (button.dataset.action === "edit-person") {
    openPersonForm(person);
    return;
  }

  if (button.dataset.action === "delete-person") {
    if (!window.confirm(`Excluir a pessoa "${person.nome}"?`)) return;

    try {
      await apiRequest(`/pessoas/${id}`, { method: "DELETE" });
      showStatus(STATUS_ID, "Pessoa excluída com sucesso.");
      await Promise.all([loadPeople(), loadPeopleOptions()]);
    } catch (error) {
      showStatus(STATUS_ID, error.message);
    }
  }
}

export function initializePeople() {
  document.getElementById(FORM_ID)
    .addEventListener("submit", submitPersonForm);

  document.getElementById(CANCEL_BUTTON_ID)
    .addEventListener("click", resetForm);

  document.getElementById(TABLE_BODY_ID)
    .addEventListener("click", handlePeopleTableClick);

  document.getElementById("btn-nova-pessoa")
    .addEventListener("click", () => openPersonForm());
}
