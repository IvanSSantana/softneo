package com.softneo.erp.service;

import com.softneo.erp.model.ItemTransacao;
import com.softneo.erp.model.Pessoa;
import com.softneo.erp.model.Produto;
import com.softneo.erp.model.Transacao;
import com.softneo.erp.repository.PessoaRepository;
import com.softneo.erp.repository.ProdutoRepository;
import com.softneo.erp.repository.TransacaoRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Sort;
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

    private final ProdutoRepository produtoRepository;
    private final PessoaRepository pessoaRepository;
    private final TransacaoRepository transacaoRepository;

    public ExportacaoService(
            ProdutoRepository produtoRepository,
            PessoaRepository pessoaRepository,
            TransacaoRepository transacaoRepository
    ) {
        this.produtoRepository = produtoRepository;
        this.pessoaRepository = pessoaRepository;
        this.transacaoRepository = transacaoRepository;
    }

    @Transactional(readOnly = true)
    public byte[] exportarExcel() {
        List<Produto> produtos = produtoRepository.findAllByOrderByNomeAsc();
        List<Pessoa> pessoas = pessoaRepository.findAllByOrderByNomeAsc();
        List<Transacao> transacoes = transacaoRepository.findAllByOrderByDataTransacaoDesc();

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            Estilos estilos = criarEstilos(workbook);

            criarResumo(workbook, estilos, produtos, pessoas, transacoes);
            criarPlanilhaEstoque(workbook, estilos, produtos);
            criarPlanilhaPessoas(workbook, estilos, pessoas);
            criarPlanilhaTransacoes(workbook, estilos, transacoes);
            criarPlanilhaItens(workbook, estilos, transacoes);
            criarPlanilhaFluxoCaixa(workbook, estilos, transacoes);

            workbook.write(output);
            return output.toByteArray();

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Não foi possível gerar o arquivo Excel.",
                    exception
            );
        }
    }

    private Estilos criarEstilos(Workbook workbook) {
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

        return new Estilos(
                headerStyle,
                currencyStyle,
                integerStyle,
                dateTimeStyle,
                dateStyle
        );
    }

    private void criarResumo(
            Workbook workbook,
            Estilos estilos,
            List<Produto> produtos,
            List<Pessoa> pessoas,
            List<Transacao> transacoes
    ) {
        Sheet sheet = workbook.createSheet("Resumo");
        criarCabecalho(sheet, estilos.header(), "Indicador", "Valor");

        BigDecimal valorEstoque = produtos.stream()
                .map(produto -> produto.getPreco()
                        .multiply(BigDecimal.valueOf(produto.getQuantidade())))
                .reduce(ZERO, BigDecimal::add);

        BigDecimal totalVendas = transacoes.stream()
                .filter(transacao -> Boolean.TRUE.equals(transacao.getTipo()))
                .map(this::calcularTotal)
                .reduce(ZERO, BigDecimal::add);

        BigDecimal totalCompras = transacoes.stream()
                .filter(transacao -> Boolean.FALSE.equals(transacao.getTipo()))
                .map(this::calcularTotal)
                .reduce(ZERO, BigDecimal::add);


        int rowIndex = 1;
        criarLinhaResumoDataTime(
                sheet,
                rowIndex++,
                "Gerado em",
                LocalDateTime.now(ZONE_ID),
                estilos.dateTime()
        );
        criarLinhaResumoNumero(sheet, rowIndex++, "Produtos cadastrados", produtos.size());
        criarLinhaResumoNumero(sheet, rowIndex++, "Pessoas cadastradas", pessoas.size());
        criarLinhaResumoNumero(sheet, rowIndex++, "Transações cadastradas", transacoes.size());
        criarLinhaResumoMoeda(sheet, rowIndex++, "Valor atual do estoque", valorEstoque, estilos.currency());
        criarLinhaResumoMoeda(sheet, rowIndex++, "Total de vendas", totalVendas, estilos.currency());
        criarLinhaResumoMoeda(sheet, rowIndex++, "Total de compras", totalCompras, estilos.currency());
        criarLinhaResumoMoeda(
                sheet,
                rowIndex++,
                "Diferença entre vendas e compras",
                totalVendas.subtract(totalCompras),
                estilos.currency()
        );

        sheet.setColumnWidth(0, 42 * 256);
        sheet.setColumnWidth(1, 58 * 256);
    }

    private void criarPlanilhaEstoque(
            Workbook workbook,
            Estilos estilos,
            List<Produto> produtos
    ) {
        Sheet sheet = workbook.createSheet("Estoque");
        criarCabecalho(
                sheet,
                estilos.header(),
                "ID",
                "Produto",
                "Descrição",
                "Preço unitário",
                "Quantidade",
                "Valor em estoque"
        );

        int rowIndex = 1;
        for (Produto produto : produtos) {
            Row row = sheet.createRow(rowIndex++);
            setNumber(row, 0, produto.getId());
            setText(row, 1, produto.getNome());
            setText(row, 2, produto.getDescricao());
            setCurrency(row, 3, produto.getPreco(), estilos.currency());
            setNumber(row, 4, produto.getQuantidade(), estilos.integer());

            BigDecimal valorEstoque = produto.getPreco()
                    .multiply(BigDecimal.valueOf(produto.getQuantidade()));
            setCurrency(row, 5, valorEstoque, estilos.currency());
        }

        finalizarPlanilha(sheet, 6);
    }

    private void criarPlanilhaPessoas(
            Workbook workbook,
            Estilos estilos,
            List<Pessoa> pessoas
    ) {
        Sheet sheet = workbook.createSheet("Pessoas");
        criarCabecalho(
                sheet,
                estilos.header(),
                "ID",
                "Nome",
                "Contato",
                "Natureza"
        );

        int rowIndex = 1;
        for (Pessoa pessoa : pessoas) {
            Row row = sheet.createRow(rowIndex++);
            setNumber(row, 0, pessoa.getId());
            setText(row, 1, pessoa.getNome());
            setText(row, 2, pessoa.getContato());
            setText(row, 3, pessoa.getNatureza() == null
                    ? "Não informada"
                    : switch (pessoa.getNatureza()) {
                        case FISICA -> "Pessoa física";
                        case JURIDICA -> "Pessoa jurídica";
                    });
        }

        finalizarPlanilha(sheet, 4);
    }

    private void criarPlanilhaTransacoes(
            Workbook workbook,
            Estilos estilos,
            List<Transacao> transacoes
    ) {
        Sheet sheet = workbook.createSheet("Transações");
        criarCabecalho(
                sheet,
                estilos.header(),
                "ID",
                "Tipo",
                "Data e hora",
                "Cliente",
                "Vendedor",
                "Quantidade de itens",
                "Total"
        );

        int rowIndex = 1;
        for (Transacao transacao : transacoes) {
            Row row = sheet.createRow(rowIndex++);
            setNumber(row, 0, transacao.getId());
            setText(row, 1, getTipoLabel(transacao));
            setDateTime(row, 2, transacao.getDataTransacao(), estilos.dateTime());
            setText(row, 3, transacao.getCliente().getNome());
            setText(row, 4, transacao.getVendedor().getNome());
            setNumber(row, 5, transacao.getItens().size(), estilos.integer());
            setCurrency(row, 6, calcularTotal(transacao), estilos.currency());
        }

        finalizarPlanilha(sheet, 7);
    }

    private void criarPlanilhaItens(
            Workbook workbook,
            Estilos estilos,
            List<Transacao> transacoes
    ) {
        Sheet sheet = workbook.createSheet("Itens");
        criarCabecalho(
                sheet,
                estilos.header(),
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
        for (Transacao transacao : transacoes) {
            for (ItemTransacao item : transacao.getItens()) {
                Row row = sheet.createRow(rowIndex++);
                setNumber(row, 0, transacao.getId());
                setText(row, 1, getTipoLabel(transacao));
                setDateTime(row, 2, transacao.getDataTransacao(), estilos.dateTime());
                setNumber(row, 3, item.getProduto().getId());
                setText(row, 4, item.getProduto().getNome());
                setNumber(row, 5, item.getQuantidade(), estilos.integer());
                setCurrency(row, 6, item.getPrecoUnitario(), estilos.currency());

                BigDecimal subtotal = item.getPrecoUnitario()
                        .multiply(BigDecimal.valueOf(item.getQuantidade()));
                setCurrency(row, 7, subtotal, estilos.currency());
            }
        }

        finalizarPlanilha(sheet, 8);
    }

    private void criarPlanilhaFluxoCaixa(
            Workbook workbook,
            Estilos estilos,
            List<Transacao> transacoes
    ) {
        Sheet sheet = workbook.createSheet("Fluxo de Caixa");
        criarCabecalho(
                sheet,
                estilos.header(),
                "Data",
                "Entradas (vendas)",
                "Saídas (compras)",
                "Saldo do dia"
        );

        Map<LocalDate, FluxoDiario> fluxoPorDia = new TreeMap<>();

        for (Transacao transacao : transacoes) {
            LocalDate data = transacao.getDataTransacao()
                    .atZone(ZONE_ID)
                    .toLocalDate();

            FluxoDiario fluxo = fluxoPorDia.computeIfAbsent(
                    data,
                    _ -> new FluxoDiario()
            );

            BigDecimal total = calcularTotal(transacao);

            if (transacao.getTipo() == true) {
                fluxo.entradas = fluxo.entradas.add(total);
            } else {
                fluxo.saidas = fluxo.saidas.add(total);
            }
        }

        int rowIndex = 1;
        for (Map.Entry<LocalDate, FluxoDiario> entry : fluxoPorDia.entrySet()) {
            Row row = sheet.createRow(rowIndex++);
            FluxoDiario fluxo = entry.getValue();

            setLocalDate(row, 0, entry.getKey(), estilos.date());
            setCurrency(row, 1, fluxo.entradas, estilos.currency());
            setCurrency(row, 2, fluxo.saidas, estilos.currency());
            setCurrency(row, 3, fluxo.entradas.subtract(fluxo.saidas), estilos.currency());
        }

        finalizarPlanilha(sheet, 4);
    }

    private void criarCabecalho(Sheet sheet, CellStyle style, String... columns) {
        Row header = sheet.createRow(0);
        header.setHeightInPoints(24);

        for (int index = 0; index < columns.length; index++) {
            Cell cell = header.createCell(index);
            cell.setCellValue(columns[index]);
            cell.setCellStyle(style);
        }

        sheet.createFreezePane(0, 1);
    }

    private void finalizarPlanilha(Sheet sheet, int columnCount) {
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

    private void criarLinhaResumoDataTime(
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

    private void criarLinhaResumoNumero(Sheet sheet, int rowIndex, String label, int value) {
        Row row = sheet.createRow(rowIndex);
        setText(row, 0, label);
        setNumber(row, 1, value);
    }

    private void criarLinhaResumoMoeda(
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

    private BigDecimal calcularTotal(Transacao transacao) {
        return transacao.getItens().stream()
                .map(item -> item.getPrecoUnitario()
                        .multiply(BigDecimal.valueOf(item.getQuantidade())))
                .reduce(ZERO, BigDecimal::add);
    }

    private String getTipoLabel(Transacao transacao) {
        return Boolean.TRUE.equals(transacao.getTipo()) ? "Venda" : "Compra";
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

    private record Estilos(
            CellStyle header,
            CellStyle currency,
            CellStyle integer,
            CellStyle dateTime,
            CellStyle date
    ) {}

    private static class FluxoDiario {
        private BigDecimal entradas = ZERO;
        private BigDecimal saidas = ZERO;
    }
}
