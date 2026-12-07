package com.softneo.erp.data;

import com.softneo.erp.dto.requests.ItemTransacaoSaveRequest;
import com.softneo.erp.dto.requests.FilialSaveRequest;
import com.softneo.erp.dto.requests.PessoaSaveRequest;
import com.softneo.erp.dto.requests.ProdutoSaveRequest;
import com.softneo.erp.dto.requests.TransacaoSaveRequest;
import com.softneo.erp.enums.NaturezaPessoa;
import com.softneo.erp.repository.PessoaRepository;
import com.softneo.erp.repository.ProdutoRepository;
import com.softneo.erp.repository.TransacaoRepository;
import com.softneo.erp.service.FilialService;
import com.softneo.erp.service.PessoaService;
import com.softneo.erp.service.ProdutoService;
import com.softneo.erp.service.TransacaoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Component
@ConditionalOnProperty(
        prefix = "softneo.seeder",
        name = "enabled",
        havingValue = "true"
)
public class DatabaseSeeder implements CommandLineRunner {

  private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);
  private static final ZoneId ERP_TIME_ZONE = ZoneId.of("America/Sao_Paulo");

  private final ProdutoService productService;
  private final PessoaService personService;
  private final FilialService filialService;
  private final TransacaoService transactionService;

  private final ProdutoRepository productRepository;
  private final PessoaRepository personRepository;
  private final TransacaoRepository transactionRepository;

  public DatabaseSeeder(
          ProdutoService productService,
          PessoaService personService,
          FilialService filialService,
          TransacaoService transactionService,
          ProdutoRepository productRepository,
          PessoaRepository personRepository,
          TransacaoRepository transactionRepository
  ) {
    this.productService = productService;
    this.personService = personService;
    this.filialService = filialService;
    this.transactionService = transactionService;
    this.productRepository = productRepository;
    this.personRepository = personRepository;
    this.transactionRepository = transactionRepository;
  }

  @Override
  @Transactional
  public void run(String... args) {
    if (databaseHasData()) {
      log.info("Seeder ignorado: já existem dados nas tabelas principais.");
      return;
    }

    log.info("Iniciando carga de dados de demonstração do SoftNeo...");

    Long notebook = createProduct(
            "Notebook Acer Aspire 5",
            "Notebook para trabalho e estudo, 8 GB RAM e SSD 512 GB.",
            "3599.90",
            10
    );

    Long mouse = createProduct(
            "Mouse Logitech M190",
            "Mouse sem fio de tamanho padrão, conexão USB.",
            "89.90",
            40
    );

    Long keyboard = createProduct(
            "Teclado Mecânico Redragon Kumara",
            "Teclado mecânico compacto com iluminação.",
            "249.90",
            18
    );

    Long monitor = createProduct(
            "Monitor LG 24 polegadas",
            "Monitor Full HD de 24 polegadas.",
            "1099.90",
            12
    );

    Long headset = createProduct(
            "Headset HyperX Cloud Stinger 2",
            "Headset com microfone integrado para chamadas e jogos.",
            "329.90",
            16
    );

    Long mariana = createPerson(
            "Mariana Oliveira",
            "mariana.oliveira@example.com",
            NaturezaPessoa.FISICA
    );

    Long carlos = createPerson(
            "Carlos Henrique Almeida",
            "carlos.almeida@example.com",
            NaturezaPessoa.FISICA
    );

    Long market = createPerson(
            "Mercado Bom Preço Ltda.",
            "contact@mercadobompreco.example",
            NaturezaPessoa.JURIDICA
    );

    Long ana = createPerson(
            "Ana Paula Souza",
            "ana.souza@example.com",
            NaturezaPessoa.FISICA
    );

    Long rafael = createPerson(
            "Rafael Martins",
            "rafael.martins@example.com",
            NaturezaPessoa.FISICA
    );

    Long distributor = createPerson(
            "Tech Distribuidora Ltda.",
            "vendas@techdistribuidora.example",
            NaturezaPessoa.JURIDICA
    );

    Long branchCentro = createBranch(
            market,
            "Unidade Centro",
            "Avenida Arthur Balsi",
            "450",
            null,
            "Centro",
            "Barra Bonita",
            "SP",
            "17340-000"
    );

    Long branchJau = createBranch(
            market,
            "Unidade Jaú",
            "Rua Major Prado",
            "620",
            null,
            "Centro",
            "Jaú",
            "SP",
            "17201-450"
    );

    createTransaction(
            market, distributor, false, 29, null,
            createItem(notebook, 4, "3100.00"),
            createItem(mouse, 15, "55.00"),
            createItem(keyboard, 8, "150.00")
    );

    createTransaction(
            mariana, ana, true, 24, branchCentro,
            createItem(notebook, 1, "3799.90"),
            createItem(mouse, 4, "89.90")
    );

    createTransaction(
            carlos, rafael, true, 21, branchJau,
            createItem(keyboard, 2, "229.90"),
            createItem(monitor, 1, "1099.90")
    );

    createTransaction(
            market, distributor, false, 18, null,
            createItem(monitor, 5, "780.00"),
            createItem(headset, 8, "240.00")
    );

    createTransaction(
            mariana, ana, true, 14, branchCentro,
            createItem(notebook, 2, "3899.90"),
            createItem(keyboard, 3, "249.90"),
            createItem(headset, 2, "329.90")
    );

    createTransaction(
            carlos, rafael, true, 10, branchJau,
            createItem(mouse, 6, "99.90"),
            createItem(monitor, 2, "1199.90")
    );

    createTransaction(
            market, distributor, false, 7, null,
            createItem(notebook, 3, "3150.00"),
            createItem(mouse, 10, "58.90"),
            createItem(headset, 5, "235.00")
    );

    createTransaction(
            mariana, ana, true, 4, branchCentro,
            createItem(notebook, 2, "3999.90"),
            createItem(mouse, 8, "104.90"),
            createItem(keyboard, 4, "269.90")
    );

    createTransaction(
            market, distributor, false, 2, null,
            createItem(keyboard, 10, "155.00"),
            createItem(monitor, 4, "790.00")
    );

    createTransaction(
            carlos, rafael, true, 0, branchJau,
            createItem(monitor, 3, "1299.90"),
            createItem(headset, 3, "359.90"),
            createItem(notebook, 1, "4099.90")
    );

    log.info("Seeder concluído: 5 produtos, 6 pessoas, 2 filiais e 10 transações.");
  }

  private boolean databaseHasData() {
    return productRepository.count() > 0
            || personRepository.count() > 0
            || transactionRepository.count() > 0;
  }

  private Long createProduct(
          String name,
          String description,
          String price,
          int quantity
  ) {
    return productService.save(
            new ProdutoSaveRequest(
                    name,
                    description,
                    new BigDecimal(price),
                    quantity
            )
    ).id();
  }

  private Long createPerson(
          String name,
          String contact,
          NaturezaPessoa nature
  ) {
    return personService.save(
            new PessoaSaveRequest(name, contact, nature)
    ).id();
  }

  private Long createBranch(
          Long pessoaJuridicaId,
          String nome,
          String logradouro,
          String numero,
          String complemento,
          String bairro,
          String cidade,
          String estado,
          String cep
  ) {
    return filialService.save(new FilialSaveRequest(
            pessoaJuridicaId,
            nome,
            logradouro,
            numero,
            complemento,
            bairro,
            cidade,
            estado,
            cep
    )).id();
  }

  private void createTransaction(
          Long customerId,
          Long sellerId,
          boolean type,
          long daysAgo,
          Long filialId,
          ItemTransacaoSaveRequest... items
  ) {
    var response = transactionService.save(
            new TransacaoSaveRequest(
                    type,
                    customerId,
                    sellerId,
                    filialId,
                    List.of(items)
            )
    );

    Instant transactionDate = LocalDate.now(ERP_TIME_ZONE)
            .minusDays(daysAgo)
            .atTime(10, 0)
            .atZone(ERP_TIME_ZONE)
            .toInstant();

    transactionRepository.findById(response.id())
            .orElseThrow(() -> new IllegalStateException(
                    "Transação recém-criada não foi encontrada: " + response.id()
            ))
            .setDataTransacao(transactionDate);
  }

  private static ItemTransacaoSaveRequest createItem(
          Long productId,
          int quantity,
          String unitPrice
  ) {
    return new ItemTransacaoSaveRequest(
            productId,
            quantity,
            new BigDecimal(unitPrice)
    );
  }
}
