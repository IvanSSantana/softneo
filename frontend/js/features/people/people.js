import { apiRequest } from "../../api/api-client.js";
import { state } from "../../shared/state.js";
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

// Traduz os valores do enum para exibição na interface.
function getNaturezaLabel(natureza) {
  const labels = {
    FISICA: "Pessoa física",
    JURIDICA: "Pessoa jurídica",
    NAO_INFORMADA: "Não informada"
  };

  return labels[natureza] ?? natureza ?? "—";
}

// Preenche os dois selects utilizando a mesma coleção de pessoas.
function populateTransactionSelects() {
  const getLabel = (person) => `${person.nome} (ID: ${person.id})`;

  setSelectOptions(
      document.getElementById("transacao-cliente"),
      "Selecione um cliente",
      state.people,
      getLabel
  );

  setSelectOptions(
      document.getElementById("transacao-vendedor"),
      "Selecione um vendedor",
      state.people,
      getLabel
  );
}

// Desenha a tabela de pessoas.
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
        createActionButton("Excluir", "delete-person", person.id)
    );

    row.append(actionsCell);

    return row;
  });

  tbody.replaceChildren(...rows);
}

// Consulta a API, atualiza o estado e redesenha a interface.
export async function loadPeople() {
  state.people = await apiRequest("/pessoas");

  renderPeople();
  populateTransactionSelects();
}

function resetForm() {
  document.getElementById("pessoa-form").reset();
  document.getElementById("pessoa-id").value = "";

  document.getElementById("pessoa-form-titulo").textContent =
    "Nova pessoa";

  document.getElementById("pessoa-form").hidden = true;
}

// Cadastra ou atualiza uma pessoa.
async function submitPersonForm(event) {
  event.preventDefault();

  const id = document.getElementById(ID_INPUT_ID).value;

  const payload = {
    nome: document.getElementById(NAME_INPUT_ID).value.trim(),
    contato:
        document.getElementById(CONTACT_INPUT_ID).value.trim() || null,
    natureza: document.getElementById(NATUREZA_INPUT_ID).value
  };

  try {
    await apiRequest(id ? `/pessoas/${id}` : "/pessoas", {
      method: id ? "PUT" : "POST",
      body: JSON.stringify(payload)
    });

    showStatus(
        STATUS_ID,
        id
            ? "Pessoa atualizada com sucesso."
            : "Pessoa cadastrada com sucesso."
    );

    resetForm();
    await loadPeople();

  } catch (error) {
    showStatus(STATUS_ID, error.message);
  }
}

// Trata os botões Editar e Excluir da tabela.
async function handlePeopleTableClick(event) {
  document.getElementById("pessoa-form-titulo").textContent =
  "Editar pessoa";

  document.getElementById(TABLE_ID).hidden = false;

  const button = event.target.closest("button[data-action]");

  if (!button) return;

  const id = Number(button.dataset.id);

  const person = state.people.find(
      (item) => Number(item.id) === id
  );

  if (!person) return;

  // Edição.
  if (button.dataset.action === "edit-person") {
    document.getElementById(ID_INPUT_ID).value = person.id;
    document.getElementById(NAME_INPUT_ID).value = person.nome ?? "";
    document.getElementById(CONTACT_INPUT_ID).value = person.contato ?? "";
    document.getElementById(NATUREZA_INPUT_ID).value =
        person.natureza ?? "NAO_INFORMADA";

    document.getElementById(CANCEL_BUTTON_ID).hidden = false;
    document.getElementById(NAME_INPUT_ID).focus();

    return;
  }

  // Exclusão.
  if (button.dataset.action === "delete-person") {
    if (!window.confirm(`Excluir a pessoa "${person.nome}"?`)) return;

    try {
      await apiRequest(`/pessoas/${id}`, {
        method: "DELETE"
      });

      showStatus(STATUS_ID, "Pessoa excluída com sucesso.");

      await loadPeople();

    } catch (error) {
      showStatus(STATUS_ID, error.message);
    }
  }
}

// Registra os eventos da funcionalidade.
export function initializePeople() {
  document.getElementById(FORM_ID)
      .addEventListener("submit", submitPersonForm);

  document.getElementById(CANCEL_BUTTON_ID)
      .addEventListener("click", resetForm);

  document.getElementById(TABLE_BODY_ID)
      .addEventListener("click", handlePeopleTableClick);

  document.getElementById("btn-nova-pessoa")
    .addEventListener("click", () => {
      resetForm();

      document.getElementById("pessoa-form-titulo").textContent = "Nova pessoa";

      document.getElementById("pessoa-form").hidden = false;

      document.getElementById("pessoa-nome").focus();
    });
}