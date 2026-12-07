import { setupNavigation } from "./shared/navigation.js";
import { showStatus } from "./shared/dom.js";

import {
  initializeProducts,
  loadProducts,
  loadProductOptions
} from "./features/products/products.js";

import {
  initializePeople,
  loadPeople,
  loadPeopleOptions
} from "./features/people/people.js";

import {
  initializeTransactions,
  loadTransactions
} from "./features/transactions/transactions.js";

import {
  initializeCashFlow,
  loadCashFlow,
} from "./features/indicators/cash-flow.js";

import { initializeExport } from "./features/export/export.js";
import {
  initializeFiliais,
  loadFiliais,
  loadFilialOptions,
  populateFilialPessoaOptions
} from "./features/filiais/filiais.js";
import {
  initializeRegionalSales,
  loadRegionalSales
} from "./features/indicators/regional-sales.js";

async function initializeApp() {
  initializeProducts();
  initializePeople();
  initializeTransactions();
  initializeCashFlow();
  initializeRegionalSales();
  initializeFiliais();
  initializeExport();

  setupNavigation((viewName) => {
    if (viewName === "indicadores") {
      loadCashFlow();
      loadRegionalSales();
    }

    if (viewName === "filiais") {
      loadFiliais();
    }
  });

  const results = await Promise.allSettled([
    loadProducts(),
    loadProductOptions(),
    loadPeople(),
    loadPeopleOptions().then(populateFilialPessoaOptions),
    loadTransactions(),
    loadFiliais(),
    loadFilialOptions()
  ]);

  const failedLoads = results.filter((result) => result.status === "rejected");

  if (failedLoads.length) {
    console.error("Falha ao carregar recursos da API:", failedLoads);
    showStatus(
      "produto-status",
      "Alguns dados não puderam ser carregados. Verifique a API, os endpoints e o CORS."
    );
  }
}

initializeApp().catch((error) => {
  console.error("Falha ao inicializar o SoftNeo:", error);
  showStatus("produto-status", error.message);
});
