import { API_BASE_URL } from "../../api/api-client.js";
import { showStatus } from "../../shared/dom.js";

const EXPORT_BUTTON_ID = "btn-exportar-excel";
const STATUS_ID = "exportacao-status";
const FILE_NAME = "softneo-exportacao.xlsx";

async function getApiErrorMessage(response) {
  const responseText = await response.text();

  if (!responseText) {
    return `Não foi possível exportar os dados (HTTP ${response.status}).`;
  }

  try {
    const body = JSON.parse(responseText);

    const fieldMessages = body.campos && typeof body.campos === "object"
      ? Object.entries(body.campos).map(([field, message]) => `${field}: ${message}`)
      : [];
    const message = body.mensagem || body.detail || body.message || body.title;

    return message
      ? [message, ...fieldMessages].join(" ")
      : `Não foi possível exportar os dados (HTTP ${response.status}).`;
  } catch {
    return responseText;
  }
}

async function downloadExcel() {
  const button = document.getElementById(EXPORT_BUTTON_ID);

  button.disabled = true;
  button.textContent = "Gerando arquivo...";
  showStatus(STATUS_ID, "Consultando os dados e gerando a planilha...");

  try {
    const response = await fetch(`${API_BASE_URL}/exportacoes/excel`, {
      method: "GET",
      headers: {
        Accept: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet, application/json"
      }
    });

    if (!response.ok) {
      throw new Error(await getApiErrorMessage(response));
    }

    const file = await response.blob();

    if (file.size === 0) {
      throw new Error("A API retornou um arquivo vazio.");
    }

    const fileUrl = URL.createObjectURL(file);
    const downloadLink = document.createElement("a");

    downloadLink.href = fileUrl;
    downloadLink.download = FILE_NAME;
    document.body.append(downloadLink);
    downloadLink.click();
    downloadLink.remove();

    // Libera a URL temporária depois que o navegador iniciar o download.
    window.setTimeout(() => URL.revokeObjectURL(fileUrl), 1000);

    showStatus(STATUS_ID, "Arquivo Excel gerado e baixado com sucesso.");
  } catch (error) {
    console.error("Falha ao exportar os dados:", error);
    showStatus(STATUS_ID, error.message);
  } finally {
    button.disabled = false;
    button.textContent = "Baixar arquivo Excel (.xlsx)";
  }
}

export function initializeExport() {
  document.getElementById(EXPORT_BUTTON_ID)
    .addEventListener("click", downloadExcel);
}
