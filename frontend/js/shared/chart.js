const CHART_JS_URL = "https://cdn.jsdelivr.net/npm/chart.js@4.6.1/dist/chart.umd.min.js";
let chartLibraryPromise = null;

export async function ensureChartJs() {
  if (window.Chart) return window.Chart;

  if (!chartLibraryPromise) {
    chartLibraryPromise = new Promise((resolve, reject) => {
      const script = document.createElement("script");
      script.src = CHART_JS_URL;
      script.async = true;

      script.onload = () => {
        if (window.Chart) {
          resolve(window.Chart);
        } else {
          chartLibraryPromise = null;
          reject(new Error("A biblioteca Chart.js foi carregada, mas não ficou disponível."));
        }
      };

      script.onerror = () => {
        chartLibraryPromise = null;
        reject(new Error("Não foi possível carregar o Chart.js. Verifique sua conexão com a internet."));
      };

      document.head.append(script);
    });
  }

  return chartLibraryPromise;
}
