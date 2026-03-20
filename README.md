# enuygun-qa-automation

Java 21 + Selenium + TestNG tabanli bu proje, ENUYGUN Junior QA case study gereksinimlerini IntelliJ uyumlu bir yapiyla ele almak icin hazirlandi.

## Kapsam

- Java 21
- Selenium WebDriver
- TestNG
- Page Object Model
- Browser secimi (`chrome` / `firefox`) ve config dosyasi
- Basarisiz testlerde screenshot alma
- Ozel HTML raporu
- Log dosyasi
- CSV export ve temel fiyat analizi artefaktlari

## Proje yapisi

```text
src
|- main/java/com/enuygun/qa
|  |- config
|  |- core
|  |- driver
|  |- model
|  |- page
|  |- report
|  \- util
\- test
   |- java/com/enuygun/qa/test
   \- resources
      |- config/test-config.properties
      \- testng.xml
```

## Case coverage

### Case 1

- `www.enuygun.com` uzerinden round-trip arama akisi
- Parametrik sehir ve tarih kullanimi
- Departure time filter (`10:00 - 18:00`)
- Sonuc rotasi, gorunen liste ve saat araligi dogrulamasi

### Case 2

- Istanbul - Ankara round-trip search
- Departure time filter
- `Turk Hava Yollari` filtresi
- Artan fiyat siralamasi dogrulamasi
- Tum sonuclarin secilen havayoluna ait oldugunun kontrolu

### Case 3

- Kritik yolculuk adimlarini otomasyon uzerinden calistirir
- Ayrica `build/artifacts/analysis/critical-path.md` dosyasina kritik akisi dokumante eder
- Route dogrulamasi ve sonuc karti gorunurlugu ile kritik yol validasyonu yapar

### Case 4

- Istanbul - Lefkosa/Nicosia icin sonuc verilerini toplar
- CSV disariya aktarir
- Airline bazli min / avg / max fiyat ozetini uretir
- Bar chart ve heat map olusturur
- Maliyet-etkin ucuslari skorlayip ayrica raporlar
- Tarih ve rota config uzerinden degistirilerek tekrar calistirilabilir

## Assessment alignment

- POM: `page`, `model`, `core`, `driver`, `util`, `report` paketleriyle uygulanmistir
- OOP: test, page object, model ve utility sorumluluklari ayrilmistir
- Browser config: Chrome / Firefox secimi `test-config.properties` ve system property ile yapilir
- Screenshot: basarisiz testlerde otomatik kaydedilir
- Reporting: ozel HTML raporu uretilir
- Logging: `automation.log` altina yazilir
- Config: rota, tarih offset, browser ve artifact ayarlari disaridan yonetilir
- Error handling: beklenen sonuc sayfasina gidilmezse URL ve page title ile birlikte acik hata verilir
- Assertion strategy: her case kendi ana gereksinimi uzerinden net assertion'lar kullanir
- Public repo: bu proje GitHub repository icin hazir Maven/TestNG yapisindadir

## IntelliJ ile acilis

1. IntelliJ IDEA icinde `Open` ile repo klasorunu ac.
2. Proje `pom.xml` uzerinden Maven projesi olarak import edilsin.
3. Project SDK olarak `JDK 21` sec.
4. `Settings > Build Tools > Maven` altinda `Bundled Maven` secili kalsin.
5. `pom.xml` otomatik taninmazsa dosyaya sag tiklayip `Add as Maven Project` de.
6. `src/test/resources/testng.xml` uzerinden TestNG suite calistir.

## Calistirma

Maven kuruluysa:

```bash
mvn test
```

Chrome (headless) override ornegi:

```bash
mvn test -Dbrowser=chrome -Dheadless=true
```

Firefox ile calistirma:

```bash
mvn test -Dbrowser=firefox -Dheadless=true
```

Farkli rota ve tarih parametreleri ile calistirma (Case 4):

```bash
mvn test ^
  -Dcase4.origin=Istanbul ^
  -Dcase4.destination=Lefkosa ^
  -Dcase4.departure.offset.days=21 ^
  -Dcase4.cost.effective.limit=7
```

## Konfig

Temel ayarlar: `src/test/resources/config/test-config.properties`

One cikan alanlar:

- `browser`
- `headless`
- `chrome.driver.path`
- `gecko.driver.path`
- `departure.offset.days`
- `return.offset.days`
- `case1.origin`
- `case1.destination`
- `case2.airline`
- `case4.destination`
- `case4.cost.effective.limit`

## Driver notlari

- Varsayilan durumda Selenium, uygun driver dosyasini otomatik yonetmeye calisir.
- Kurumsal ag, proxy veya kisitli ortam varsa `chrome.driver.path` ya da `gecko.driver.path` alanina local driver executable yolu verilebilir.
- IntelliJ icinde kosarken gerekirse Run Configuration altina `SE_CACHE_PATH=build/selenium-cache` environment variable'i eklenebilir.

## Artefaktlar

Calisma sonrasi cikan dosyalar:

- HTML raporu: `build/artifacts/reports/index.html`
- Screenshotlar: `build/artifacts/screenshots`
- Log dosyasi: `build/artifacts/logs/automation.log`
- CSV ve analiz ciktisi: `build/artifacts/analysis`

Case 4 altinda dinamik artifact isimleri rota ve tarihe gore olusur:

- `*-results.csv`
- `*-airline-price-summary.txt`
- `*-airline-price-summary.png`
- `*-price-heatmap.png`
- `*-cost-effective-flights.csv`

## Case 4 gorsel ciktisi

Case 4 calistiginda asagidaki gorseller olusur:

- Airline bazli fiyat ozeti: `build/artifacts/analysis/*-airline-price-summary.png`
- Zaman dilimi heatmap: `build/artifacts/analysis/*-price-heatmap.png`

Repository icine ornek rapor gorseli koymak isterseniz, `docs/images` altina kopyalayip README'ye markdown image olarak ekleyebilirsiniz:

```md
![Airline Price Summary](docs/images/airline-price-summary.png)
![Price Heatmap](docs/images/price-heatmap.png)
```

## Known limitations

- ENUYGUN canli UI sik degistigi icin locator'lar zamanla update gerektirebilir.
- Canli sitede flight widget bazen otel akisina yonlendirme yapabilir; bu durumda test fail edebilir.
- Network/proxy/captcha gibi dis etkenler test stabilitesini etkileyebilir.

## Notlar

- Locator secimleri icin ENUYGUN ana sayfasinin guncel `data-testid` alanlari kullanildi.
- Sonuc sayfasinda ise daha dayanikli olmasi icin text tabanli ve generic kart parse yaklasimi da eklendi.
- Firefox konfigurasyonu desteklenir; ancak local makinede Firefox kurulu olmadan calistirilamaz.
- ENUYGUN Turkish UI tarafinda Nicosia aramasi `Lefkosa` olarak kullanilmistir.
- Canli sitede flight widget zaman zaman otel sonucuna yonlendirme yaptigi icin bazi testler site davranisi nedeniyle fail olabilir; framework bu durumu rapor ve log icinde acikca gosterir.
- Cost-effective algoritmasi fiyat agirlikli (`%70`) ve sure agirlikli (`%30`) skor kullanir; direkt ucuslara kucuk bir bonus uygular.
