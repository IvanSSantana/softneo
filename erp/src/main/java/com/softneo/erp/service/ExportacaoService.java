package com.softneo.erp.service;

import com.softneo.erp.model.Endereco;
import com.softneo.erp.model.Filial;
import com.softneo.erp.model.ItemTransacao;
import com.softneo.erp.model.Pessoa;
import com.softneo.erp.model.Produto;
import com.softneo.erp.model.Transacao;
import com.softneo.erp.repository.FilialRepository;
import com.softneo.erp.repository.PessoaRepository;
import com.softneo.erp.repository.ProdutoRepository;
import com.softneo.erp.repository.TransacaoRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class ExportacaoService {

    private static final ZoneId ZONE_ID = ZoneId.of("America/Sao_Paulo");
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final ProdutoRepository productRepository;
    private final PessoaRepository personRepository;
    private final FilialRepository filialRepository;
    private final TransacaoRepository transactionRepository;

    public ExportacaoService(
            ProdutoRepository productRepository,
            PessoaRepository personRepository,
            FilialRepository filialRepository,
            TransacaoRepository transactionRepository
    ) {
        this.productRepository = productRepository;
        this.personRepository = personRepository;
        this.filialRepository = filialRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public byte[] exportExcel() {
        List<Produto> products = productRepository.findAllByOrderByNomeAsc();
        List<Pessoa> people = personRepository.findAllByOrderByNomeAsc();
        List<Filial> branches = filialRepository.findAllByOrderByNomeAsc();
        List<Transacao> transactions = transactionRepository.findAllByOrderByDataTransacaoDesc();

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            Styles styles = createStyles(workbook);

            createSummary(workbook, styles, products, people, branches, transactions);
            createInventorySheet(workbook, styles, products);
            createPeopleSheet(workbook, styles, people);
            createBranchesSheet(workbook, styles, branches);
            createTransactionsSheet(workbook, styles, transactions);
            createItemsSheet(workbook, styles, transactions);
            createCashFlowSheet(workbook, styles, transactions);

            workbook.write(output);
            return output.toByteArray();

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Não foi possível gerar o arquivo Excel.",
                    exception
            );
        }
    }

    private Styles createStyles(Workbook workbook) {
        DataFormat dataFormat = workbook.createDataFormat();

        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setColor(IndexedColors.BLACK.getIndex());

        CellStyle headerStyle = workbook.createCellStyle();
        headerStyle.setFont(headerFont);
        headerStyle.setFillForegroundColor(IndexedColors.LIGHT_ORANGE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        headerStyle.setBorderBottom(BorderStyle.THIN);

        CellStyle currencyStyle = workbook.createCellStyle();
        currencyStyle.setDataFormat(dataFormat.getFormat("\"R$\" #,##0.00"));

        CellStyle integerStyle = workbook.createCellStyle();
        integerStyle.setDataFormat(dataFormat.getFormat("#,##0"));

        CellStyle dateTimeStyle = workbook.createCellStyle();
        dateTimeStyle.setDataFormat(dataFormat.getFormat("dd/mm/yyyy hh:mm"));

        CellStyle dateStyle = workbook.createCellStyle();
        dateStyle.setDataFormat(dataFormat.getFormat("dd/mm/yyyy"));

        return new Styles(
                headerStyle,
                currencyStyle,
                integerStyle,
                dateTimeStyle,
                dateStyle
        );
    }

    private void createSummary(
            Workbook workbook,
            Styles styles,
            List<Produto> products,
            List<Pessoa> people,
            List<Filial> branches,
            List<Transacao> transactions
    ) {
        Sheet sheet = workbook.createSheet("Resumo");
        createHeader(sheet, styles.header(), "Indicador", "Valor");

        BigDecimal inventoryValue = products.stream()
                .map(product -> product.getPreco()
                        .multiply(BigDecimal.valueOf(product.getQuantidade())))
                .reduce(ZERO, BigDecimal::add);

        BigDecimal totalSales = transactions.stream()
                .filter(transaction -> Boolean.TRUE.equals(transaction.getTipo()))
                .map(this::calculateTotal)
                .reduce(ZERO, BigDecimal::add);

        BigDecimal totalPurchases = transactions.stream()
                .filter(transaction -> Boolean.FALSE.equals(transaction.getTipo()))
                .map(this::calculateTotal)
                .reduce(ZERO, BigDecimal::add);


        int rowIndex = 1;
        createSummaryDateTimeRow(
                sheet,
                rowIndex++,
                "Gerado em",
                LocalDateTime.now(ZONE_ID),
                styles.dateTime()
        );
        createSummaryNumberRow(sheet, rowIndex++, "Produtos cadastrados", products.size());
        createSummaryNumberRow(sheet, rowIndex++, "Pessoas cadastradas", people.size());
        createSummaryNumberRow(sheet, rowIndex++, "Filiais cadastradas", branches.size());
        createSummaryNumberRow(sheet, rowIndex++, "Transações cadastradas", transactions.size());
        createSummaryCurrencyRow(sheet, rowIndex++, "Valor atual do estoque", inventoryValue, styles.currency());
        createSummaryCurrencyRow(sheet, rowIndex++, "Total de vendas", totalSales, styles.currency());
        createSummaryCurrencyRow(sheet, rowIndex++, "Total de compras", totalPurchases, styles.currency());
        createSummaryCurrencyRow(
                sheet,
                rowIndex++,
                "Diferença entre vendas e compras",
                totalSales.subtract(totalPurchases),
                styles.currency()
        );

        sheet.setColumnWidth(0, 42 * 256);
        sheet.setColumnWidth(1, 58 * 256);
    }

    private void createInventorySheet(
            Workbook workbook,
            Styles styles,
            List<Produto> products
    ) {
        Sheet sheet = workbook.createSheet("Estoque");
        createHeader(
                sheet,
                styles.header(),
                "ID",
                "Produto",
                "Descrição",
                "Preço unitário",
                "Quantidade",
                "Valor em estoque"
        );

        int rowIndex = 1;
        for (Produto product : products) {
            Row row = sheet.createRow(rowIndex++);
            setNumber(row, 0, product.getId());
            setText(row, 1, product.getNome());
            setText(row, 2, product.getDescricao());
            setCurrency(row, 3, product.getPreco(), styles.currency());
            setNumber(row, 4, product.getQuantidade(), styles.integer());

            BigDecimal inventoryValue = product.getPreco()
                    .multiply(BigDecimal.valueOf(product.getQuantidade()));
            setCurrency(row, 5, inventoryValue, styles.currency());
        }

        finishSheet(sheet, 6);
    }

    private void createPeopleSheet(
            Workbook workbook,
            Styles styles,
            List<Pessoa> people
    ) {
        Sheet sheet = workbook.createSheet("Pessoas");
        createHeader(
                sheet,
                styles.header(),
                "ID",
                "Nome",
                "Contato",
                "Natureza"
        );

        int rowIndex = 1;
        for (Pessoa person : people) {
            Row row = sheet.createRow(rowIndex++);
            setNumber(row, 0, person.getId());
            setText(row, 1, person.getNome());
            setText(row, 2, person.getContato());
            setText(row, 3, person.getNatureza() == null
                    ? "Não informada"
                    : switch (person.getNatureza()) {
                        case FISICA -> "Pessoa física";
                        case JURIDICA -> "Pessoa jurídica";
                    });
        }

        finishSheet(sheet, 4);
    }

    private void createBranchesSheet(
            Workbook workbook,
            Styles styles,
            List<Filial> branches
    ) {
        Sheet sheet = workbook.createSheet("Filiais");
        createHeader(
                sheet,
                styles.header(),
                "ID",
                "Pessoa jurídica",
                "Filial",
                "Logradouro",
                "Número",
                "Complemento",
                "Bairro",
                "Cidade",
                "Estado",
                "CEP"
        );

        int rowIndex = 1;
        for (Filial branch : branches) {
            Endereco address = branch.getEndereco();
            Row row = sheet.createRow(rowIndex++);
            setNumber(row, 0, branch.getId());
            setText(row, 1, branch.getPessoaJuridica().getNome());
            setText(row, 2, branch.getNome());
            setText(row, 3, address.getLogradouro());
            setText(row, 4, address.getNumero());
            setText(row, 5, address.getComplemento());
            setText(row, 6, address.getBairro());
            setText(row, 7, address.getCidade());
            setText(row, 8, address.getEstado());
            setText(row, 9, address.getCep());
        }

        finishSheet(sheet, 10);
    }

    private void createTransactionsSheet(
            Workbook workbook,
            Styles styles,
            List<Transacao> transactions
    ) {
        Sheet sheet = workbook.createSheet("Transações");
        createHeader(
                sheet,
                styles.header(),
                "ID",
                "Tipo",
                "Data e hora",
                "Cliente",
                "Vendedor",
                "Filial",
                "Cidade da venda",
                "Estado da venda",
                "Quantidade de itens",
                "Total"
        );

        int rowIndex = 1;
        for (Transacao transaction : transactions) {
            Row row = sheet.createRow(rowIndex++);
            setNumber(row, 0, transaction.getId());
            setText(row, 1, getTransactionTypeLabel(transaction));
            setDateTime(row, 2, transaction.getDataTransacao(), styles.dateTime());
            setText(row, 3, transaction.getCliente().getNome());
            setText(row, 4, transaction.getVendedor().getNome());
            setText(row, 5, transaction.getFilial() == null ? null : transaction.getFilial().getNome());
            setText(row, 6, transaction.getCidadeFilial());
            setText(row, 7, transaction.getEstadoFilial());
            setNumber(row, 8, transaction.getItens().size(), styles.integer());
            setCurrency(row, 9, calculateTotal(transaction), styles.currency());
        }

        finishSheet(sheet, 10);
    }

    private void createItemsSheet(
            Workbook workbook,
            Styles styles,
            List<Transacao> transactions
    ) {
        Sheet sheet = workbook.createSheet("Itens");
        createHeader(
                sheet,
                styles.header(),
                "ID da transação",
                "Tipo da transação",
                "Data e hora",
                "ID do produto",
                "Produto",
                "Quantidade",
                "Preço unitário",
                "Subtotal"
        );

        int rowIndex = 1;
        for (Transacao transaction : transactions) {
            for (ItemTransacao item : transaction.getItens()) {
                Row row = sheet.createRow(rowIndex++);
                setNumber(row, 0, transaction.getId());
                setText(row, 1, getTransactionTypeLabel(transaction));
                setDateTime(row, 2, transaction.getDataTransacao(), styles.dateTime());
                setNumber(row, 3, item.getProduto().getId());
                setText(row, 4, item.getProduto().getNome());
                setNumber(row, 5, item.getQuantidade(), styles.integer());
                setCurrency(row, 6, item.getPrecoUnitario(), styles.currency());

                BigDecimal subtotal = item.getPrecoUnitario()
                        .multiply(BigDecimal.valueOf(item.getQuantidade()));
                setCurrency(row, 7, subtotal, styles.currency());
            }
        }

        finishSheet(sheet, 8);
    }

    private void createCashFlowSheet(
            Workbook workbook,
            Styles styles,
            List<Transacao> transactions
    ) {
        Sheet sheet = workbook.createSheet("Fluxo de Caixa");
        createHeader(
                sheet,
                styles.header(),
                "Data",
                "Entradas (vendas)",
                "Saídas (compras)",
                "Saldo acumulado"
        );

        Map<LocalDate, DailyCashFlow> cashFlowByDay = new TreeMap<>();

        for (Transacao transaction : transactions) {
            LocalDate date = transaction.getDataTransacao()
                    .atZone(ZONE_ID)
                    .toLocalDate();

            DailyCashFlow cashFlow = cashFlowByDay.computeIfAbsent(
                    date,
                    _ -> new DailyCashFlow()
            );

            BigDecimal totalAmount = calculateTotal(transaction);

            if (Boolean.TRUE.equals(transaction.getTipo())) {
                cashFlow.entries = cashFlow.entries.add(totalAmount);
            } else {
                cashFlow.outflows = cashFlow.outflows.add(totalAmount);
            }
        }

        int rowIndex = 1;
        BigDecimal accumulatedBalance = ZERO;

        for (Map.Entry<LocalDate, DailyCashFlow> entry : cashFlowByDay.entrySet()) {
            Row row = sheet.createRow(rowIndex++);
            DailyCashFlow cashFlow = entry.getValue();

            accumulatedBalance = accumulatedBalance
                    .add(cashFlow.entries)
                    .subtract(cashFlow.outflows);

            setLocalDate(row, 0, entry.getKey(), styles.date());
            setCurrency(row, 1, cashFlow.entries, styles.currency());
            setCurrency(row, 2, cashFlow.outflows, styles.currency());
            setCurrency(row, 3, accumulatedBalance, styles.currency());
        }

        finishSheet(sheet, 4);
    }

    private void createHeader(Sheet sheet, CellStyle style, String... columns) {
        Row header = sheet.createRow(0);
        header.setHeightInPoints(24);

        for (int index = 0; index < columns.length; index++) {
            Cell cell = header.createCell(index);
            cell.setCellValue(columns[index]);
            cell.setCellStyle(style);
        }

        sheet.createFreezePane(0, 1);
    }

    private void finishSheet(Sheet sheet, int columnCount) {
        sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(
                0,
                Math.max(0, sheet.getLastRowNum()),
                0,
                columnCount - 1
        ));

        for (int column = 0; column < columnCount; column++) {
            sheet.autoSizeColumn(column);
        }
    }

    private void createSummaryDateTimeRow(
            Sheet sheet,
            int rowIndex,
            String label,
            LocalDateTime value,
            CellStyle style
    ) {
        Row row = sheet.createRow(rowIndex);
        setText(row, 0, label);

        Cell cell = row.createCell(1);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void createSummaryNumberRow(Sheet sheet, int rowIndex, String label, int value) {
        Row row = sheet.createRow(rowIndex);
        setText(row, 0, label);
        setNumber(row, 1, value);
    }

    private void createSummaryCurrencyRow(
            Sheet sheet,
            int rowIndex,
            String label,
            BigDecimal value,
            CellStyle style
    ) {
        Row row = sheet.createRow(rowIndex);
        setText(row, 0, label);
        setCurrency(row, 1, value, style);
    }

    private BigDecimal calculateTotal(Transacao transaction) {
        return transaction.getItens().stream()
                .map(item -> item.getPrecoUnitario()
                        .multiply(BigDecimal.valueOf(item.getQuantidade())))
                .reduce(ZERO, BigDecimal::add);
    }

    private String getTransactionTypeLabel(Transacao transaction) {
        return Boolean.TRUE.equals(transaction.getTipo()) ? "Venda" : "Compra";
    }

    private void setText(Row row, int column, String value) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value == null || value.isBlank() ? "—" : value);
    }

    private void setNumber(Row row, int column, long value) {
        row.createCell(column).setCellValue(value);
    }

    private void setNumber(Row row, int column, int value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void setCurrency(Row row, int column, BigDecimal value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value == null ? 0 : value.doubleValue());
        cell.setCellStyle(style);
    }

    private void setDateTime(Row row, int column, Instant value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(LocalDateTime.ofInstant(value, ZONE_ID));
        cell.setCellStyle(style);
    }

    private void setLocalDate(Row row, int column, LocalDate value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value.atStartOfDay());
        cell.setCellStyle(style);
    }

    private record Styles(
            CellStyle header,
            CellStyle currency,
            CellStyle integer,
            CellStyle dateTime,
            CellStyle date
    ) {}

    private static class DailyCashFlow {
        private BigDecimal entries = ZERO;
        private BigDecimal outflows = ZERO;
    }
}
