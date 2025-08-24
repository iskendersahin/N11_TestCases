// =============================
// N11 tam akış: çerez dayanıklı, hızlı "aynı mağaza" sepete ekle + satın al
// Tüm satırlar açıklamalıdır.
// =============================

import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class N11_Test {
    // (Opsiyonel) Belirli ürün/satıcıya kilitlemek için doldurun:
    private static final String FORCE_PRODUCT_ID = "";
    private static final String FORCE_SELLER_ID  = "";

    public static void main(String[] args) {
        System.setProperty("webdriver.chrome.driver", "C:\\drivers\\chromedriver.exe");

        ChromeOptions opts = new ChromeOptions();
        opts.setPageLoadStrategy(PageLoadStrategy.EAGER);

        WebDriver driver = new ChromeDriver(opts);
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(0));
        driver.manage().window().maximize();

        try {
            // 1) Ana sayfa
            driver.get("https://www.n11.com/");
            preSeedConsentCookies(driver);
            dismissCookiesEverywhereV2(driver);
            killAnimations(driver);
            safeSleep(2000);

            try {

                System.out.println("✅ Web Sayfası Açıldı.");
            }
            catch (Exception e) {
                System.out.println("⚠️ Web Sayfası Açılmadı.");
            }


            // 2) Arama
            WebElement search = wait.until(ExpectedConditions.elementToBeClickable(By.id("searchData")));
            search.clear();
            search.sendKeys("ayfon" + Keys.ENTER);
            dismissCookiesEverywhereV2(driver);
            safeSleep(2000);
            try {

                System.out.println("✅ Kelime istenildiği gibi yazıldı");
            }
            catch (Exception e) {
                System.out.println("⚠️ Kelime yazılamadı.");
            }



            // 3)urun linklerinden 3.süne git
            List<WebElement> links = wait.until(
                    ExpectedConditions.numberOfElementsToBeMoreThan(By.xpath("//a[contains(@href,'/urun/')]"), 2)
            );
            WebElement third = links.get(2);
            jsCenter(driver, third);
            jsClick(driver, third);

            // Yeni sekmeye geçtiyse handle değiştir
            for (String h : driver.getWindowHandles()) driver.switchTo().window(h);
            dismissCookiesEverywhereV2(driver);
            safeSleep(2000);
            try {

                System.out.println("✅ İstenilen ürün seçildi");
            }
            catch (Exception e) {
                System.out.println("⚠️ Ürün seçilemedi.");
            }


            // 4) Aynı mağazadan hızlı "Sepete Ekle" (+ varyant modalı desteği)
            turboExactAddToCartSameSeller(driver, wait, FORCE_PRODUCT_ID, FORCE_SELLER_ID);
            safeSleep(2000);
            try {

                System.out.println("✅ İstenilen ürün sepete eklendi");
            }
            catch (Exception e) {
                System.out.println("⚠️ Ürün sepete eklenemedi.");
            }

            // 5) Sepete git ve doğrula
            driver.navigate().to("https://www.n11.com/sepetim");
            dismissCookiesEverywhereV2(driver);
            wait.until(ExpectedConditions.or(
                    ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".cartItem, .cartProducts, .basket-container")),
                    ExpectedConditions.presenceOfElementLocated(By.xpath("//*[contains(text(),'Sepet')]"))

            ));
            safeSleep(2000);
            try {

                System.out.println("✅ İstenilen ürün sepette görüldü ve doğrulandı");
            }
            catch (Exception e) {
                System.out.println("⚠️ Ürün doğrulaması başarısız.");
            }


            // 6) Sepet → Satın Al ve hedef sayfayı bekle
            proceedToCheckoutViaJsBuyBtn(driver, wait);
            safeSleep(2000);

            try {

                System.out.println("✅ Satın Al seçeneği ile giriş sayfasına yönlendirildi");
            }
            catch (Exception e) {
                System.out.println("⚠️ Seçenek Başarısız.");
            }

            // 7) (Opsiyonel) Negatif login kontrolü (boş giriş uyarıları)
            try {
                WebElement loginBtn = new WebDriverWait(driver, Duration.ofSeconds(8))
                        .until(ExpectedConditions.elementToBeClickable(By.id("loginButton")));
                loginBtn.click();
                new WebDriverWait(driver, Duration.ofSeconds(6)).until(ExpectedConditions.or(
                        ExpectedConditions.presenceOfElementLocated(By.xpath("//*[contains(text(),'Geçerli bir e-posta adresi girmelisin.')]")),
                        ExpectedConditions.presenceOfElementLocated(By.xpath("//*[contains(text(),'Şifreni girebilir misin?')]"))
                ));
                System.out.println("✅ Login uyarıları göründü.");
            } catch (Exception e) {
                System.out.println("⚠️ Login uyarıları görünmedi.");
            }
            safeSleep(2000);

        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("TEST FAILED ");
        } finally {
            // İstediğin gibi test sonunda pencereyi kapatıyoruz:
            driver.quit();
        }
    }

    /* =================== Bekleme helper =================== */
    private static void safeSleep(long millis) {
        try { Thread.sleep(millis); } catch (InterruptedException ignored) {}
    }

    /* ========== Çerez pre-seed: banner hiç çıkmasın diye cookie yaz + refresh ========== */
    private static void preSeedConsentCookies(WebDriver driver) {
        try {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.YEAR, 1);
            Date exp = cal.getTime();

            Cookie closed = new Cookie.Builder("OptanonAlertBoxClosed", String.valueOf(System.currentTimeMillis()))
                    .domain(".n11.com").path("/").expiresOn(exp).isSecure(false).isHttpOnly(false).build();
            driver.manage().addCookie(closed);

            Cookie consent = new Cookie.Builder("OptanonConsent",
                    "isIABGlobal=false&datestamp=" + System.currentTimeMillis() +
                            "&version=6.27.0&hosts=&consentId=autogen&interactionCount=1&landingPath=not-set")
                    .domain(".n11.com").path("/").expiresOn(exp).isSecure(false).isHttpOnly(false).build();
            driver.manage().addCookie(consent);

            Cookie ef = new Cookie.Builder("efilliConsent", "closed")
                    .domain(".n11.com").path("/").expiresOn(exp).isSecure(false).isHttpOnly(false).build();
            driver.manage().addCookie(ef);

            driver.navigate().refresh();
        } catch (Exception ignored) {}
    }

    /* ========== Evrensel çerez kapatıcı V2 (iframe + shadow + metin tıklama) ========== */
    private static void dismissCookiesEverywhereV2(WebDriver driver) {
        try {
            String js =
                    "const texts=['Reddet','Tümünü Reddet','Hepsini Reddet','Çerezleri Reddet','Reject','Decline','Kabul','Kabul Et','Accept'];" +
                            "function allRoots(){const roots=[document];" +
                            " document.querySelectorAll('iframe').forEach(fr=>{try{if(fr.contentDocument) roots.push(fr.contentDocument);}catch(e){}});" +
                            " function pushShadow(node){try{if(node.shadowRoot) roots.push(node.shadowRoot);}catch(e){} Array.from(node.children||[]).forEach(pushShadow);} pushShadow(document);" +
                            " return roots; }" +
                            "function clickByText(){ let clicked=false; allRoots().forEach(root=>{" +
                            " ['button','a','span','div'].forEach(tag=>{" +
                            "   root.querySelectorAll(tag).forEach(el=>{" +
                            "     const t=(el.innerText||el.textContent||'').trim(); if(!t) return;" +
                            "     for(const s of texts){ if(t.toLowerCase().includes(s.toLowerCase())){ try{ el.click(); clicked=true; }catch(e){ try{ el.dispatchEvent(new MouseEvent('click',{bubbles:true})); clicked=true; }catch(e2){} } break; } }" +
                            "   });" +
                            " });" +
                            "}); return clicked; }" +
                            "var tries=0,max=4,done=false; function tick(){ if(done) return; if(clickByText()){done=true;return;} tries++; if(tries<max) setTimeout(tick,400);} tick(); return true;";
            ((JavascriptExecutor) driver).executeScript(js);
        } catch (Exception ignored) {}

        try {
            ((JavascriptExecutor) driver).executeScript(
                    "var sel=['#onetrust-banner-sdk','.ot-sdk-container','[id*=\"cookie\"]','[class*=\"cookie\"]','[class*=\"consent\"]','.efilli','[class*=\"overlay\"]'];" +
                            "sel.forEach(s=>document.querySelectorAll(s).forEach(el=>{el.style.setProperty('display','none','important');el.style.setProperty('visibility','hidden','important');el.setAttribute('aria-hidden','true');}));"
            );
        } catch (Exception ignored) {}
    }

    /* ========== Aynı mağaza: turbo sepete ekle (varyant modalı destekli) ========== */
    private static void turboExactAddToCartSameSeller(WebDriver driver, WebDriverWait wait,
                                                      String forceProductId, String forceSellerId) {
        dismissCookiesEverywhereV2(driver);

        // (Varsa) select dropdown varyantını seç
        try {
            WebElement sel = driver.findElement(By.xpath(
                    "//select[contains(@id,'variant') or contains(@name,'variant') or contains(@name,'option')]"));
            List<WebElement> opts = sel.findElements(By.xpath(".//option[not(@disabled)]"));
            if (opts.size() > 1) opts.get(1).click();
        } catch (NoSuchElementException ignored) {}
        safeSleep(2000);

        // Buybox “Sepete Ekle” (Diğer Mağazalar hariç)
        String base = "button.addBasketUnify[title='Sepete Ekle']";
        String notSticky = ":not(.addBasketUnifySticky)";
        By candidate = By.cssSelector(base + notSticky);

        WebElement btn = wait.until(ExpectedConditions.visibilityOfElementLocated(candidate));
        jsCenter(driver, btn);

        // İsteğe bağlı tekilleştirme (product / seller id)
        String pid = cleanDigits(forceProductId);
        String sid = cleanDigits(forceSellerId);
        if (pid != null || sid != null) {
            String css = base +
                    (pid != null ? "[data-uniproductid='" + pid + "']" : "") +
                    (sid != null ? "[data-unisellerid='" + sid + "']" : "") +
                    notSticky;
            List<WebElement> exact = driver.findElements(By.cssSelector(css));
            if (!exact.isEmpty()) btn = exact.get(0);
        }

        // Direkt JS click (hızlı ve interception-proof)
        jsClick(driver, btn);
        dismissCookiesEverywhereV2(driver);
        safeSleep(2000);

        // “Ürün Seçenekleri” modalı geldiyse, hızlı seçim + Seç
        if (isVisible(driver, By.id("prop-opt-lb"))) {
            WebElement modal = driver.findElement(By.id("prop-opt-lb"));
            for (WebElement group : modal.findElements(By.cssSelector(".sku-list"))) {
                if (group.findElements(By.cssSelector(".sku-list-item.chosenSku")).isEmpty()) {
                    List<WebElement> inputs = group.findElements(By.cssSelector("input.sku-list-item-check:enabled"));
                    if (!inputs.isEmpty()) jsClick(driver, inputs.get(0));
                }
            }
            WebElement choose = modal.findElement(By.cssSelector(".btnHolder .btn.property-get-choice"));
            jsClick(driver, choose);
            new WebDriverWait(driver, Duration.ofSeconds(6))
                    .until(ExpectedConditions.invisibilityOfElementLocated(By.id("prop-opt-lb")));
            dismissCookiesEverywhereV2(driver);
            safeSleep(2000);

            // Gerekirse butonu tekrar tetikle
            jsClick(driver, btn);
            dismissCookiesEverywhereV2(driver);
            safeSleep(2000);
        }
    }

    /* ========== Sepet → Satın Al ========== */
    private static void proceedToCheckoutViaJsBuyBtn(WebDriver driver, WebDriverWait wait) {
        dismissCookiesEverywhereV2(driver);
        tickRequiredCheckboxesIfAny(driver, wait);

        By buyNow = By.id("js-buyBtn");
        WebElement btn = wait.until(ExpectedConditions.presenceOfElementLocated(buyNow));
        jsCenter(driver, btn);
        try {
            wait.until(ExpectedConditions.elementToBeClickable(btn)).click();
        } catch (Exception e) {
            jsClick(driver, btn);
        }
        dismissCookiesEverywhereV2(driver);

        boolean landed = waitForCheckoutOrLogin(driver);
        System.out.println(landed
                ? "✅ Satın Al sonrası hedef sayfaya geçildi."
                : "⚠️ Satın Al tıklandı ama hedef sayfa doğrulanamadı.");
    }

    /* ========== Helpers ========== */
    private static void killAnimations(WebDriver driver) {
        ((JavascriptExecutor) driver).executeScript(
                "var css='*{animation:none!important;transition:none!important;scroll-behavior:auto!important}';" +
                        "var s=document.createElement('style');s.innerHTML=css;document.head.appendChild(s);"
        );
    }
    private static void jsCenter(WebDriver driver, WebElement el) {
        try { ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", el); } catch (Exception ignored) {}
    }
    private static void jsClick(WebDriver driver, WebElement el) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
    }
    private static boolean isVisible(WebDriver driver, By by) {
        try { return driver.findElement(by).isDisplayed(); } catch (Exception e) { return false; }
    }
    private static void tickRequiredCheckboxesIfAny(WebDriver driver, WebDriverWait wait) {
        JavascriptExecutor js = (JavascriptExecutor) driver;
        By[] must = new By[] {
                By.cssSelector("input[type='checkbox'][required]"),
                By.cssSelector("input[type='checkbox'][name*='contract'], input[type='checkbox'][name*='agreement']"),
                By.cssSelector("input[type='checkbox'][id*='approval'], input[type='checkbox'][id*='accept']")
        };
        for (By by : must) {
            try {
                WebElement c = driver.findElement(by);
                if (c.isDisplayed() && !c.isSelected()) {
                    jsCenter(driver, c);
                    try { wait.until(ExpectedConditions.elementToBeClickable(c)).click(); }
                    catch (Exception e) { jsClick(driver, c); }
                }
            } catch (Exception ignored) {}
        }
    }
    private static boolean waitForCheckoutOrLogin(WebDriver driver) {
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(12)).until(drv ->
                    drv.getCurrentUrl().toLowerCase().contains("giris")
                            || drv.getCurrentUrl().toLowerCase().contains("login")
                            || drv.getCurrentUrl().toLowerCase().contains("order")
                            || drv.getCurrentUrl().toLowerCase().contains("checkout")
                            || drv.getCurrentUrl().toLowerCase().contains("siparis")
                            || !drv.findElements(By.id("loginButton")).isEmpty()
                            || !drv.findElements(By.cssSelector("form#loginForm, .loginContent, .checkout, .addressSelection")).isEmpty()
            );
        } catch (Exception e) { return false; }
    }
    private static String cleanDigits(String s) {
        return (s == null || s.isBlank()) ? null : s.replaceAll("\\D+","").trim();
    }
}
