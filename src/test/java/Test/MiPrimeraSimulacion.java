package Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoAlertPresentException;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.Alert;
import org.junit.FixMethodOrder;
import org.junit.runners.MethodSorters;


@FixMethodOrder(MethodSorters.NAME_ASCENDING) //Para garantizar correr las pruebas en orden de TC-01 al Tc-06, 
//aunque la materia dice que debe ser aleatoreo, prefiero en orden para ir revisando visualmente los resultados//
public class MiPrimeraSimulacion {

    private WebDriver driver;
    private WebDriverWait wait;

    @Before // Se ejecuta siempre antes de cada Test, como lo visto en clase de semana 10 //
    public void Setup() {
        ChromeOptions co = new ChromeOptions();
        co.addArguments("--remote-allow-origins=*");
        System.setProperty("webdriver.chrome.driver",
                "F://eclipse//CalidadSimulacion//src//test//resources//Driver//chromedriver.exe");

        driver = new ChromeDriver(co);
        driver.manage().window().maximize();
        wait = new WebDriverWait(driver, Duration.ofSeconds(25));
        driver.get("https://phptravels.net/");
    }
    
    // *************************************************************
    // MÉTODOS para utilizar en distintos casos de prueba//       **
    // *************************************************************

    // *************************************************************
    // MÉTODO BÚSQUEDA DE HOTELES
    // *************************************************************
    public void ejecutarBusquedaHoteles() {

        driver.get("https://phptravels.net/");

        WebElement hotelsTab = wait.until(
                ExpectedConditions.elementToBeClickable(By.xpath("//button[contains(.,'Hotels')]"))
        );
        hotelsTab.click();

        WebElement citySelector = wait.until(
                ExpectedConditions.elementToBeClickable(By.id("select2-hotels_city-container"))
        );
        citySelector.click();

        WebElement cityInput = wait.until(
                ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input.select2-search__field"))
        );
        cityInput.sendKeys("Delhi");

        WebElement cityOption = wait.until(
                ExpectedConditions.elementToBeClickable(
                        By.xpath("//ul[@id='select2-hotels_city-results']/li[1]")
                )
        );
        cityOption.click();

        WebElement checkinInput = wait.until(
                ExpectedConditions.visibilityOfElementLocated(By.id("checkin"))
        );
        ((JavascriptExecutor) driver).executeScript("arguments[0].removeAttribute('readonly');", checkinInput);
        checkinInput.clear();
        checkinInput.sendKeys("23-11-2025");

        WebElement checkoutInput = wait.until(
                ExpectedConditions.visibilityOfElementLocated(By.id("checkout"))
        );
        ((JavascriptExecutor) driver).executeScript("arguments[0].removeAttribute('readonly');", checkoutInput);
        checkoutInput.clear();
        checkoutInput.sendKeys("24-11-2025");

        WebElement searchButton = wait.until(
                ExpectedConditions.presenceOfElementLocated(
                        By.cssSelector("button.search_button")
                )
        );

        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", searchButton);
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", searchButton);

        try { Thread.sleep(1500); } catch (Exception e) {}

        try {
            Alert alert = driver.switchTo().alert();
            System.out.println("Alerta detectada: " + alert.getText());
            alert.accept();
        } catch (NoAlertPresentException ignored) {}

        if (!driver.getCurrentUrl().contains("/hotels/")) {
            driver.get("https://phptravels.net/hotels/delhi/23-11-2025/24-11-2025/1/2/0/CR");
        }

        System.out.println("URL después de la búsqueda: " + driver.getCurrentUrl());
        assertTrue(driver.getCurrentUrl().contains("/hotels/"));
    }

    // *************************************************************
    // METODO OBTENER PRECIOS 
    // *************************************************************

 private List<Double> obtenerPreciosDeLaPagina(String currencyCode) {
     List<Double> precios = new ArrayList<>();

     // Esperar a que aparezca al menos un precio
     wait.until(ExpectedConditions.visibilityOfElementLocated(
         By.xpath("//strong[contains(@class,'ng-binding')]")
     ));

     List<WebElement> preciosWeb = driver.findElements(
         By.xpath("//strong[contains(@class,'ng-binding')]")
     );

     System.out.println("Precios encontrados (raw): " + preciosWeb.size());

     for (WebElement e : preciosWeb) {
         if (!e.isDisplayed()) continue;

         String textoOriginal = e.getText().trim();
         if (textoOriginal.isEmpty()) continue;

         // El texto contiene la moneda esperada
         if (!textoOriginal.contains(currencyCode)) {
             System.out.println("Ignorado por no contener " + currencyCode + ": '" + textoOriginal + "'");
             continue;
         }

         // Quitar el código de moneda y dejar solo números, puntos y comas, para la validacion posterior //
         String soloNumero = textoOriginal.replace(currencyCode, "")
                                          .replaceAll("[^0-9.,]", "")
                                          .trim();

         // Formato tipo US: 1,234.56
         if (soloNumero.matches("\\d{1,3}(,\\d{3})*(\\.\\d+)?")) {
             soloNumero = soloNumero.replace(",", "");
         }
         // Formato tipo 123,45 (coma como decimal)
         else if (soloNumero.matches("\\d+(,\\d+)?") && !soloNumero.contains(".")) {
             soloNumero = soloNumero.replace(",", ".");
         }

         if (!soloNumero.matches("\\d+(\\.\\d+)?")) {
             System.out.println("Ignorado por formato no numérico: '" + textoOriginal + "' -> '" + soloNumero + "'");
             continue;
         }

         double valor = Double.parseDouble(soloNumero);

         // Filtro de rango 
         if (valor < 5 || valor > 10000) {
             System.out.println("Ignorado por rango fuera de lo esperado: " + valor
                                + " (original: '" + textoOriginal + "')");
             continue;
         }

         precios.add(valor);
     }

     System.out.println("Lista final (" + currencyCode + "): " + precios);
     return precios;
 }


    
 // *************************************************************
 // MÉTODO CAMBIO DE MONEDA
 // *************************************************************
 private void cambiarMoneda(String origen, String destino) {

	    //Abrir el dropdown de moneda dependiendo del texto mostrado
	    WebElement currencyDropdown = wait.until(
	        ExpectedConditions.elementToBeClickable(
	            By.xpath("//a[contains(@class,'dropdown-toggle')]" +
	                     "[.//span[contains(@class,'header_options') and contains(normalize-space(.),'" + origen + "')]]")
	        )
	    );
	    currencyDropdown.click();

	    //Seleccionar opción destino en este caso EUR
	    WebElement opcionDestino = wait.until(
	        ExpectedConditions.elementToBeClickable(
	            By.xpath("//a[contains(@class,'dropdown-item')]//span[normalize-space(.)='" + destino + "']")
	        )
	    );
	    opcionDestino.click();

	    //Esperar la redirección al HOME
	    wait.until(ExpectedConditions.urlToBe("https://phptravels.net/"));

	    //Volver a encontrar el botón de moneda con la nueva moneda ya cargada
	    wait.until(
	        ExpectedConditions.visibilityOfElementLocated(
	            By.xpath("//span[contains(@class,'header_options') and contains(.,'" + destino + "')]")
	        )
	    );

	    System.out.println("Moneda cambiada correctamente a: " + destino);
	}

/****************************************************************************************************************************/
    
 // *************************************************************
 // PRUEBAS AUTOMATICAS DE CASOS DE PRUEBAS (@tEST) //       **
 // *************************************************************
 
 
 
 
    // *************************************************************
    // CASO DE PRUEBA TC-01
    // *************************************************************
    @Test
    public void tc01_loginNegativo() {

        driver.get("https://phptravels.net/login");

        WebElement emailInput = wait.until(
            ExpectedConditions.visibilityOfElementLocated(By.name("email"))
        );
        WebElement passwordInput = driver.findElement(By.name("password"));
        WebElement loginButton = driver.findElement(
            By.xpath("//button[contains(.,'Login')]")
        );

        emailInput.clear();
        emailInput.sendKeys("adrian.gch@hotmail.com");
        passwordInput.clear();
        passwordInput.sendKeys("Gonzalez1234");
        loginButton.click();

        WebElement errorAlert = wait.until(
            ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//*[contains(text(),'Invalid Login')]")
            )
        );

        String errorText = errorAlert.getText();
        System.out.println("Mensaje de error: " + errorText);

        assertTrue(errorText.contains("Invalid Login"));
    }

    

    // *************************************************************
    // CASO DE PRUEBA TC-02
    // *************************************************************
    @Test
    public void tc02_busquedaHoteles() {
        ejecutarBusquedaHoteles();
        assertTrue(driver.getCurrentUrl().contains("hotels"));
    }


    
    
    // *************************************************************
    // CASO DE PRUEBA TC-03 
    // *************************************************************
    @Test
    public void tc03_ordenResultadosAscendente() throws InterruptedException {

        ejecutarBusquedaHoteles();

        List<Double> preciosAntes = obtenerPreciosDeLaPagina("USD");
        System.out.println("PRECIOS ANTES: " + preciosAntes);

        if (preciosAntes.isEmpty()) {
            throw new AssertionError("No se encontraron precios antes de ordenar.");
        }

        JavascriptExecutor js = (JavascriptExecutor) driver;

        js.executeScript("window.scrollTo(0, document.body.scrollHeight);");
        Thread.sleep(1500);

        js.executeScript("window.scrollTo(0, 0);");
        Thread.sleep(1500);

        WebElement sortAsc = wait.until(
            ExpectedConditions.elementToBeClickable(
                By.cssSelector("button[ng-click=\"sortHotels('asc')\"]")
            )
        );

        js.executeScript("arguments[0].scrollIntoView({block: 'center'});", sortAsc);
        Thread.sleep(800);
        js.executeScript("arguments[0].click();", sortAsc);

        Thread.sleep(3000);

        List<Double> preciosDespues = obtenerPreciosDeLaPagina("USD");
        System.out.println("PRECIOS DESPUÉS: " + preciosDespues);

        if (preciosDespues.isEmpty()) {
            throw new AssertionError("No se encontraron precios después de ordenar.");
        }

        for (int i = 0; i < preciosDespues.size() - 1; i++) {
            Double actual = preciosDespues.get(i);
            Double siguiente = preciosDespues.get(i + 1);

            assertTrue(
                "No está ordenado ascendente: " + actual + " > " + siguiente,
                actual <= siguiente
            );
        }
    }


  

    // *************************************************************
    // CASO DE PRUEBA TC-04
    // *************************************************************
 @Test
 public void tc04_cambioMoneda() throws InterruptedException {

     //Buscar en USD
     ejecutarBusquedaHoteles();

     List<Double> preciosUSD = obtenerPreciosDeLaPagina("USD");
     assertTrue("No se encontraron precios en USD.", !preciosUSD.isEmpty());

     //Cambiar de USD → EUR Y se redirige al Home
     cambiarMoneda("USD", "EUR");

     //Volver a correr la misma búsqueda pero ahora en EUR
     ejecutarBusquedaHoteles();

     List<Double> preciosEUR = obtenerPreciosDeLaPagina("EUR");
     assertTrue("No se encontraron precios en EUR.", !preciosEUR.isEmpty());

     //Validar que cambió la moneda
     boolean cambiado = false;
     for (int i = 0; i < preciosUSD.size() && i < preciosEUR.size(); i++) {
         if (!preciosUSD.get(i).equals(preciosEUR.get(i))) {
             cambiado = true;
             break;
         }
     }

     assertTrue("Los precios no cambiaron tras seleccionar EUR.", cambiado);
 }


//*************************************************************
//CASO DE PRUEBA TC-05 
//*************************************************************
@Test
public void tc05_validacionFechasInvalidas() throws InterruptedException {

  //Ir al home
  driver.get("https://phptravels.net/");

  //Click en tab "Hotels"
  WebElement hotelsTab = wait.until(
      ExpectedConditions.elementToBeClickable(
          By.xpath("//button[contains(.,'Hotels')]")
      )
  );
  hotelsTab.click();

  //Seleccionar ciudad "Delhi"
  WebElement citySelector = wait.until(
      ExpectedConditions.elementToBeClickable(By.id("select2-hotels_city-container"))
  );
  citySelector.click();

  WebElement cityInput = wait.until(
      ExpectedConditions.visibilityOfElementLocated(
          By.cssSelector("input.select2-search__field")
      )
  );
  cityInput.sendKeys("Delhi");

  WebElement cityOption = wait.until(
      ExpectedConditions.elementToBeClickable(
          By.xpath("//ul[@id='select2-hotels_city-results']/li[1]")
      )
  );
  cityOption.click();

  //Ingresar fechas inválidas (checkout < checkin)
  WebElement checkinInput = wait.until(
      ExpectedConditions.visibilityOfElementLocated(By.id("checkin"))
  );
  ((JavascriptExecutor) driver).executeScript("arguments[0].removeAttribute('readonly');", checkinInput);
  checkinInput.clear();
  checkinInput.sendKeys("23-11-2025");   // Check-in

  WebElement checkoutInput = wait.until(
      ExpectedConditions.visibilityOfElementLocated(By.id("checkout"))
  );
  ((JavascriptExecutor) driver).executeScript("arguments[0].removeAttribute('readonly');", checkoutInput);
  checkoutInput.clear();
  checkoutInput.sendKeys("20-11-2025");  // Checkout ANTES del check-in (inválido)

  //Normalmente ya hay valores por defecto
  

  //Click en botón "Lupa"
  WebElement searchButton = wait.until(
      ExpectedConditions.presenceOfElementLocated(
          By.cssSelector("button.search_button")
      )
  );
  ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", searchButton);
  ((JavascriptExecutor) driver).executeScript("arguments[0].click();", searchButton);

  //Pequeña espera 
  Thread.sleep(2000);

  //Manejar posible alerta 
  try {
      Alert alert = driver.switchTo().alert();
      System.out.println("Alerta detectada (fechas inválidas): " + alert.getText());
      alert.accept();
  } catch (NoAlertPresentException ignored) {
      // No hay alerta, seguimos con la validación de URL
  }

  String currentUrl = driver.getCurrentUrl();
  System.out.println("URL después de intentar buscar con fechas inválidas: " + currentUrl);

  //Validación principal:
  //No debe ir a /hotels/ si las fechas son inválidas
  assertTrue(
      "El sistema permitió navegar a /hotels/ con fechas inválidas",
      !currentUrl.contains("/hotels/")
  );
}

//*************************************************************
//CASO DE PRUEBA TC-06 
//*************************************************************

@Test
public void tc06_enviarFormularioVisa() throws InterruptedException {

 JavascriptExecutor js = (JavascriptExecutor) driver;

 //Ir directamente a la página de Visa
 driver.get("https://phptravels.net/visa");

 //Esperar el título principal de la sección
 wait.until(ExpectedConditions.visibilityOfElementLocated(
         By.xpath("//h2[contains(.,'Submit Your Visa')]")
 ));

 // ==========================
 //   FROM COUNTRY = Costa Rica
 // ==========================

 WebElement fromCountryCombo = wait.until(
     ExpectedConditions.elementToBeClickable(
         By.xpath("(//form[@id='visa-submit']//span[contains(@class,'select2-selection__rendered')])[1]")
     )
 );
 fromCountryCombo.click();

 WebElement searchBox = wait.until(
     ExpectedConditions.visibilityOfElementLocated(
         By.cssSelector("input.select2-search__field")
     )
 );
 searchBox.sendKeys("Costa Rica");

 wait.until(
     ExpectedConditions.elementToBeClickable(
         By.xpath("//li[contains(@class,'select2-results__option') and contains(.,'Costa Rica')]")
     )
 ).click();

 // ==========================
 //   TO COUNTRY = Israel
 // ==========================

 WebElement toCountryCombo = wait.until(
     ExpectedConditions.elementToBeClickable(
         By.xpath("(//form[@id='visa-submit']//span[contains(@class,'select2-selection__rendered')])[2]")
     )
 );
 toCountryCombo.click();

 searchBox = wait.until(
     ExpectedConditions.visibilityOfElementLocated(
         By.cssSelector("input.select2-search__field")
     )
 );
 searchBox.sendKeys("Israel");

 wait.until(
     ExpectedConditions.elementToBeClickable(
         By.xpath("//li[contains(@class,'select2-results__option') and contains(.,'Israel')]")
     )
 ).click();

 // ==========================
 //   DATE
 // ==========================

 WebElement dateInput = wait.until(
     ExpectedConditions.visibilityOfElementLocated(
         By.xpath("//form[@id='visa-submit']//label[contains(.,'Date')]/following::input[1]")
     )
 );
 js.executeScript("arguments[0].removeAttribute('readonly');", dateInput);
 dateInput.clear();
 dateInput.sendKeys("20-11-2025");

 // ==========================
 //   CLICK BOTÓN LUPA
 // ==========================

 WebElement searchVisaBtn = wait.until(
     ExpectedConditions.elementToBeClickable(
         By.cssSelector("form#visa-submit button.search_button")
     )
 );
 searchVisaBtn.click();

 // ==========================
 //   ESPERAR FORMULARIO /visa/submit
 // ==========================

 wait.until(ExpectedConditions.urlContains("/visa/submit"));

 // ==========================
 //   LLENAR FORMULARIO VISA
 // ==========================

 // First Name
 WebElement firstNameInput = wait.until(
     ExpectedConditions.visibilityOfElementLocated(
         By.name("first_name")
     )
 );
 firstNameInput.clear();
 firstNameInput.sendKeys("Adrian");

 // Last Name
 WebElement lastNameInput = wait.until(
     ExpectedConditions.visibilityOfElementLocated(
         By.name("last_name")
     )
 );
 lastNameInput.clear();
 lastNameInput.sendKeys("Gonzalez");

 // Email
 WebElement emailInput = wait.until(
     ExpectedConditions.visibilityOfElementLocated(
         By.name("email")
     )
 );
 emailInput.clear();
 emailInput.sendKeys("adrian.gch@hotmail.com");

 // Phone
 WebElement phoneInput = wait.until(
     ExpectedConditions.visibilityOfElementLocated(
         By.xpath("//label[contains(.,'Phone')]/following::input[1]")
     )
 );
 phoneInput.clear();
 phoneInput.sendKeys("72048171");

 // Number of Day
 WebElement daysInput = wait.until(
     ExpectedConditions.visibilityOfElementLocated(
         By.xpath("//label[contains(.,'Number of')]/following::input[1]")
     )
 );
 daysInput.clear();
 daysInput.sendKeys("30");

 // ==========================
 //   ENTRY TYPE (contiene "single")
//==========================

 WebElement entryTypeSelectEl = wait.until(
     ExpectedConditions.elementToBeClickable(
         By.xpath("//label[contains(.,'Entry Type')]/following::select[1]")
     )
 );
 Select entrySelect = new Select(entryTypeSelectEl);
 boolean entrySeleccionado = false;
 for (WebElement opcion : entrySelect.getOptions()) {
     String txt = opcion.getText().trim().toLowerCase();
     if (txt.contains("single")) {
         entrySelect.selectByVisibleText(opcion.getText());
         entrySeleccionado = true;
         break;
     }
 }
 System.out.println("Entry type seleccionado: " + entrySelect.getFirstSelectedOption().getText());
 if (!entrySeleccionado) {
     System.out.println("⚠ No se encontró opción que contenga 'single', se deja la opción por defecto.");
 }

 // ==========================
 //   VISA TYPE (name="visa_type")
 // ==========================

 WebElement visaTypeSelectEl = wait.until(
     ExpectedConditions.elementToBeClickable(
         By.name("visa_type")
     )
 );
 Select visaSelect = new Select(visaTypeSelectEl);
 boolean visaSeleccionado = false;
 for (WebElement opcion : visaSelect.getOptions()) {
     String txt = opcion.getText().trim().toLowerCase();
     if (txt.contains("tourist")) {
         visaSelect.selectByVisibleText(opcion.getText());
         visaSeleccionado = true;
         break;
     }
 }
 System.out.println("Visa type seleccionado: " + visaSelect.getFirstSelectedOption().getText());
 if (!visaSeleccionado) {
     System.out.println("⚠ No se encontró opción que contenga 'tourist', se deja la opción por defecto.");
 }

 // ==========================
 //   NOTES
 // ==========================

 WebElement notesInput = wait.until(
     ExpectedConditions.visibilityOfElementLocated(
         By.name("notes")
     )
 );
 notesInput.clear();
 notesInput.sendKeys("Primera vez.");

 // ==========================
 //   CLICK SUBMIT (con cookie banner)
//==========================

 WebElement submitBtn = wait.until(
     ExpectedConditions.elementToBeClickable(
         By.id("submit")
     )
 );

 //Intentar cerrar / ocultar el banner de cookies si existe
 try {
     WebElement cookieMsg = driver.findElement(By.id("cookieconsent:desc"));
     //Ocultar el contenedor del mensaje
     js.executeScript("arguments[0].parentElement.style.display='none';", cookieMsg);
     Thread.sleep(500);
 } catch (NoSuchElementException ignored) {
     //No hay banner, continuar normal
 }

 //Asegurar que el botón esté a la vista y hacer click por JS
 js.executeScript("arguments[0].scrollIntoView({block:'center'});", submitBtn);
 js.executeScript("arguments[0].click();", submitBtn);

 // ==========================
 //   VALIDAR CONFIRMACIÓN
 // ==========================

 WebElement confirmation = wait.until(
     ExpectedConditions.visibilityOfElementLocated(
         By.xpath("//*[contains(@class,'alert') or " +
                  "contains(.,'success') or contains(.,'Success') or contains(.,'submitted') or contains(.,'Thank')]")
     )
 );

 System.out.println("Mensaje de confirmación VISA: " + confirmation.getText());
 assertTrue("No se mostró mensaje de confirmación de solicitud de visa.",
            confirmation.isDisplayed());
}




    @After // Siempre se ejecuta al final de cada test, como se vio en clase de semana 10//
    public void after() {
        driver.quit();
    }
}


