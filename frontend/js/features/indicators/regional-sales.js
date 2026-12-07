import { apiRequest } from "../../api/api-client.js";
import { formatCurrency } from "../../shared/formatters.js";
import { createCell, renderEmptyRow, showStatus } from "../../shared/dom.js";
import { ensureChartJs } from "../../shared/chart.js";

const BRAZIL_TIME_ZONE = "America/Sao_Paulo";

let regionalSalesChart = null;
let latestRequestId = 0;

function getToday() {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: BRAZIL_TIME_ZONE,
    year: "numeric",
    month: "2-digit",
    day: "2-digit"
  }).formatToParts(new Date());

  const values = Object.fromEntries(
    parts.filter((part) => part.type !== "literal").map((part) => [part.type, part.value])
  );

  return `${values.year}-${values.month}-${values.day}`;
}

function getFirstDayOfMonth(dateValue) {
  return `${dateValue.slice(0, 7)}-01`;
}

function renderSummary(response) {
  document.getElementById("regional-total-vendas").textContent =
    formatCurrency(response.totalVendas ?? 0);
  document.getElementById("regional-quantidade-vendas").textContent =
    String(response.quantidadeVendas ?? 0);
  document.getElementById("regional-vendas-sem-filial").textContent =
    String(response.vendasSemFilial ?? 0);
}

function renderTable(regions) {
  const tbody = document.getElementById("regional-vendas-tbody");

  if (!regions.length) {
    renderEmptyRow(tbody, 4, "Nenhuma venda com filial encontrada no período.");
    return;
  }

  const rows = regions.map((region) => {
    const row = document.createElement("tr");
    row.append(
      createCell(region.regiao),
      createCell(region.estado),
      createCell(region.quantidadeVendas),
      createCell(formatCurrency(region.totalVendas))
    );
    return row;
  });

  tbody.replaceChildren(...rows);
}

function renderChart(response, ChartConstructor) {
  const canvas = document.getElementById("regional-vendas-chart");
  const regions = response.regioes ?? [];

  if (regionalSalesChart) {
    regionalSalesChart.destroy();
    regionalSalesChart = null;
  }

  if (!regions.length) return;

  regionalSalesChart = new ChartConstructor(canvas.getContext("2d"), {
    type: "bar",
    data: {
      labels: regions.map((region) => region.regiao),
      datasets: [{
        label: "Total de vendas",
        data: regions.map((region) => Number(region.totalVendas ?? 0)),
        backgroundColor: "rgba(255, 160, 30, 0.82)",
        borderColor: "#c77b08",
        borderWidth: 1,
        borderRadius: 5
      }]
    },
    options: {
      indexAxis: "y",
      responsive: true,
      maintainAspectRatio: false,
      plugins: {
        legend: { display: false },
        tooltip: {
          callbacks: {
            label(context) {
              return `Vendas: ${formatCurrency(context.parsed.x)}`;
            }
          }
        }
      },
      scales: {
        x: {
          beginAtZero: true,
          ticks: {
            callback(value) {
              return new Intl.NumberFormat("pt-BR", {
                notation: "compact",
                style: "currency",
                currency: "BRL"
              }).format(value);
            }
          }
        },
        y: {
          grid: { display: false }
        }
      }
    }
  });
}

export async function loadRegionalSales() {
  const startInput = document.getElementById("regional-data-inicio");
  const endInput = document.getElementById("regional-data-fim");
  const groupingInput = document.getElementById("regional-agrupamento");
  const button = document.getElementById("btn-atualizar-vendas-regiao");

  if (!startInput.value || !endInput.value) {
    showStatus("regional-vendas-status", "Informe o início e o fim do período.");
    return;
  }

  const params = new URLSearchParams({
    inicio: startInput.value,
    fim: endInput.value,
    agrupamento: groupingInput.value
  });

  const requestId = ++latestRequestId;
  button.disabled = true;
  button.textContent = "Carregando...";

  try {
    const [response, ChartConstructor] = await Promise.all([
      apiRequest(`/indicadores/vendas-por-regiao?${params.toString()}`),
      ensureChartJs()
    ]);

    if (requestId !== latestRequestId) return;

    renderSummary(response);
    renderTable(response.regioes ?? []);
    renderChart(response, ChartConstructor);

    const groupingLabel = response.agrupamento === "CIDADE" ? "cidade" : "estado";
    const noBranchMessage = response.vendasSemFilial > 0
      ? ` ${response.vendasSemFilial} venda(s) não possuem filial e ficaram fora da análise regional.`
      : "";

    showStatus(
      "regional-vendas-status",
      `Relatório agrupado por ${groupingLabel} atualizado.${noBranchMessage}`
    );
  } catch (error) {
    if (requestId === latestRequestId) {
      showStatus("regional-vendas-status", error.message);
    }
  } finally {
    if (requestId === latestRequestId) {
      button.disabled = false;
      button.textContent = "Atualizar relatório";
    }
  }
}

export async function refreshRegionalSalesIfVisible() {
  const dashboard = document.getElementById("view-indicadores");
  if (dashboard && !dashboard.hidden) {
    await loadRegionalSales();
  }
}

export function initializeRegionalSales() {
  const today = getToday();
  document.getElementById("regional-data-inicio").value = getFirstDayOfMonth(today);
  document.getElementById("regional-data-fim").value = today;

  document.getElementById("regional-vendas-filtros")
    .addEventListener("submit", (event) => {
      event.preventDefault();
      loadRegionalSales();
    });
}
