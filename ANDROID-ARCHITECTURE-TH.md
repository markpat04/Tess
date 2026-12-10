# แบบแอป Android สำหรับอ่านสลิปและจดรายจ่ายบน Samsung Galaxy

10 ธันวาคม 2569 · แบบสำหรับลงมือพัฒนา

ผู้ใช้เปิดแอปแล้วเห็นรายจ่ายจากสลิปที่แอปธนาคารบันทึกไว้ในเครื่อง แตะยอดรวมเพื่อดูรายการที่ประกอบเป็นยอดนั้น และแก้ยอดที่อ่านผิดได้จากภาพต้นทาง สมาชิกครอบครัวใช้สมุดของตัวเองบนเครื่องของตัวเอง รุ่นแรกใช้ได้ในโหมดเครื่องบินและไม่มีค่าเซิร์ฟเวอร์หรือค่า OCR ต่อใบ

อ้างอิงพฤติกรรมที่เหมียวจดเผยแพร่ เช่น การพบสลิปเมื่อเปิดแอป การเก็บยอดและชื่อผู้รับ การจดเอง และการสรุปตามหมวดหรือธนาคาร ใช้ชื่อ แบรนด์ ไอคอน ข้อความ งานภาพ และหน้าจอของโครงการเอง ขอบเขตต่อไปนี้ระบุสิ่งที่สร้างและตรวจรับได้จากข้อมูลสาธารณะ [เหมียวจด](https://www.meowjot.com/) · [Google Play](https://play.google.com/store/apps/details?hl=th&id=tech.kbtg.meowjot)

## ขอบเขตที่ผู้ใช้ได้รับ

| งานของผู้ใช้ | รุ่นครอบครัว |
| --- | --- |
| ตั้งค่าครั้งแรก | เลือกอัลบั้มสลิปของแต่ละธนาคาร เห็นจำนวนแหล่งที่เชื่อมแล้ว และเลือกย้อนหลัง 30 วันหรือเริ่มจากวันนี้ ค่าเริ่มต้นค้น 30 วันในแหล่งที่อนุญาต |
| พบสลิปใหม่ | เปิดแอปแล้วสแกนส่วนเพิ่ม อัปเดตยอดเมื่อประมวลผลเสร็จ มีปุ่มสแกนซ้ำและสถานะสิทธิ์ งานเบื้องหลังทำเมื่อ Android อนุญาต |
| เพิ่มหลักฐานเอง | เลือกรูปผ่าน Photo Picker หรือแชร์จาก Gallery พร้อมจดเงินสดหรือรายการไม่มีภาพได้ |
| ตรวจยอด | แสดงวันเวลา บาทและสตางค์ ผู้รับ หมวด แท็ก ธนาคาร และสถานะตรวจหลักฐาน กรองช่วงเวลาและธนาคารได้ |
| สรุป | หน้าแรกแสดงยอดรายจ่ายเดือนนี้ตามรายการที่ยืนยันแล้ว แตะหมวดเพื่อเปิดรายการ ดูรายรับแยกและแสดงจำนวนรายการรอตรวจพร้อมทางแก้ |
| ย้ายเครื่อง | ส่งออก CSV เอง หรือสร้างไฟล์สำรองเข้ารหัสและกู้คืนบน Galaxy เครื่องใหม่ ตั้งเวลาของรายการจากเวลาบนสลิปและแสดงเป็นเวลาไทย |

ฟีเจอร์บัตรเครดิต การรับข้อมูลจากแจ้งเตือน สมุดร่วมหลายคน และระบบสะสมรางวัลอยู่ในขอบเขตพิจารณาของรุ่นถัดไป หากครอบครัวต้องการใช้ [ฟีเจอร์ที่เหมียวจดประกาศ](https://play.google.com/store/apps/details?hl=th&id=tech.kbtg.meowjot)

เริ่ม UI ด้วยสี่ปลายทาง คือ ภาพรวม รายการ กล่องตรวจ และตั้งค่า เพิ่มปุ่มจดเองที่หน้ารายการ เมื่อแหล่งสิทธิ์หลุด ให้ปุ่มเชื่อมใหม่อยู่กับชื่ออัลบั้มนั้น รายละเอียดรายการแสดงจำนวนเงิน ทิศทาง วันเวลา หมวด และปุ่มเปิดภาพเมื่อยังเข้าถึงได้ วางรายการผิดพลาดพร้อมเหตุผลแบบอ่านได้ เช่น “พบสองยอดในภาพ” หรือ “ยังแยกเงินเข้าและเงินออกไม่ได้” ใช้ Material 3 ธีมสีครามและตัวอักษรตามระบบ รองรับ TalkBack ฟอนต์ขยาย โหมดมืด และหน้าจอภาษาไทย สีเป็นข้อมูลเสริมของข้อความสถานะ

## สแต็กที่เลือก

| ส่วน | ทางเลือกตั้งต้น |
| --- | --- |
| Android | Kotlin, Coroutines และ Flow, Jetpack Compose Material 3, ViewModel และ Navigation Compose ใช้ Android framework APIs สำหรับการเข้าถึงรูป |
| เวอร์ชันเครื่อง | Galaxy arm64-v8a, Android 13 ขึ้นไปเป็นฐานตั้งต้น ทดสอบรุ่นต่ำสุดกับรุ่น Samsung ที่บ้านใช้ก่อนล็อก minSdk 33 ใช้ compileSdk 37 และ targetSdk 37 เป็นฐานทดสอบของรุ่นเผยแพร่ |
| เครื่องมือ build | Android Studio รุ่น stable, AGP 9.4.x + Gradle Wrapper 9.6.x ตามตาราง compatibility, JDK 17, Compose BOM 2026.12.00 ใช้ Kotlin ที่เข้ากับ AGP และ Compose Compiler และล็อกแพตช์ที่ CI ผ่านใน version catalog |
| OCR | iApp OpenThai 2.0 OCR Text revision `v2.0.0` เท่านั้น รัน ONNX Runtime Android CPU บนเครื่อง กำหนด preprocessing และ CTC decoding ตาม pipeline ของ revision เดียวกัน |
| งานนำเข้า | Photo Picker, Android Sharesheet, โฟลเดอร์ SAF, MediaStore ในโหมดที่ผู้ใช้ให้สิทธิ์และระบุแหล่งเอง, WorkManager งานคิวและสแกนซ้ำ |
| สมุดและการตั้งค่า | Room กับ SQLCipher for Android รุ่นปัจจุบันที่รองรับ 16 KB, Android Keystore ห่อกุญแจ DB, DataStore สำหรับค่าที่ไม่อ่อนไหว |
| วัดผล | Macrobenchmark และ Baseline Profiles สำหรับ startup/scroll, benchmark harness สำหรับ OCR และการตรวจยอดบน Galaxy |
| เผยแพร่ | GitHub สาธารณะสำหรับซอร์ส ใบอนุญาต และ CI, signed APK สำหรับครอบครัวผ่าน Android Limited Distribution |

แหล่งอ้างอิงสแต็ก [AGP และ Gradle](https://developer.android.com/build/releases/about-agp) · [AGP 9.4](https://developer.android.com/build/releases/agp-9-4-0-release-notes) · [Compose BOM](https://developer.android.com/develop/ui/compose/bom) · [ONNX Runtime Mobile](https://onnxruntime.ai/docs/tutorials/mobile/) · [SQLCipher และ 16 KB](https://www.zetetic.net/blog/2025/06/26/sqlcipher-for-android-16kb-page-size-support/) · [Baseline Profiles](https://developer.android.com/topic/performance/baselineprofiles/overview)

ตีความ “Thai OCR 2.0” ว่าคือ OpenThai 2.0 OCR Text ของ iApp ตามแผนเดิม รุ่นนี้มีตัวตรวจตำแหน่งข้อความและตัวอ่านบรรทัดภาษาไทยรวมประมาณ 4.2 MB ตาม model card ผู้เผยแพร่เปลี่ยนปลายทางลิงก์เดิมไปเป็นรุ่นใหม่ ให้ดาวน์โหลดจาก repo ปัจจุบันโดยระบุ `revision="v2.0.0"` จากนั้นบันทึก commit และ SHA-256 ของ `det.onnx`, `rec.onnx`, `rec_dict.txt` และ `config.json` ใน `model-lock.json` ทั้ง CI และ build รุ่นเผยแพร่ต้องตรวจไฟล์กับข้อมูลนี้ก่อนบรรจุ APK พร้อมตรวจ LICENSE และ NOTICE ของ revision ที่ใช้ ค่าความเร็วใน model card มาจากงานเอกสารบนเดสก์ท็อป ต้องวัดซ้ำกับสลิปบน Galaxy [แผนเดิม](PRODUCT-LAUNCH-TH.md) · [Model card 2.0](https://huggingface.co/iapp/OpenThai2.0-OCR-Text/blob/main/README.md) · [คำแนะนำคง OCR รุ่นเดิม](https://openthai.ai/en/openthai2p2-ocr)

## สถาปัตยกรรมและขอบเขตโมดูล

เทียบสองแบบคือ Kotlin เสิร์ฟ UI โดยมี OCR worker รันในเครื่อง กับ Kotlin ส่งรูปไป OCR บนคอมที่บ้าน แบบแรกเลือกเป็น production เพราะสมาชิกอ่านสลิปได้ตอนไม่อยู่บ้าน คิวและสมุดอยู่บนเครื่องเดียว และค่าให้บริการเป็นศูนย์ ใช้เครื่องพัฒนาเป็นตัวอ้างอิงผลจาก pipeline รุ่นเดียวกันในช่วงพิสูจน์

```mermaid
flowchart TD
    Photos["SAF folder / MediaStore / Picker / Share"] --> Import["ตรวจสิทธิ์และลงคิวนำเข้า"]
    Import --> Queue["Room queue + image digest"]
    Queue --> OCR["OpenThai 2.0 Text / ONNX CPU"]
    OCR --> Parser["แปลงผลและตรวจฟิลด์ตามรูปแบบธนาคาร"]
    Parser --> Ledger["Room / SQLCipher"]
    Compose["Compose / ViewModel"] <--> Ledger
    Ledger --> Export["สำรองเข้ารหัส / CSV ที่ผู้ใช้สั่ง"]
```

เริ่มด้วยโมดูล Gradle `:app` สำหรับ UI, Android adapters, WorkManager และ Room, `:ledger` สำหรับกฎเงินกับการจับคู่หลักฐานแบบ Kotlin ล้วน, `:ocr` สำหรับตัวเชื่อม ONNX, preprocessing และ assets และ `:benchmark` สำหรับ Macrobenchmark ให้ `:app` เชื่อมสองโมดูลหลักและเป็นเจ้าของ Room ส่วน `:ocr` รู้จักเพียงอินพุตภาพและผลอ่าน ขอบเขตสัญญาตั้งต้นอยู่ด้านล่าง

```kotlin
interface SlipSource {
    suspend fun readBatch(cursor: SourceCursor?, limit: Int): CandidateBatch
}
interface SlipOcr {
    suspend fun read(image: SlipImage): RecognizedPage
}
interface SlipParser {
    fun parse(page: RecognizedPage, source: SourceHint): SlipDecision
}
interface Ledger {
    suspend fun enqueue(batch: CandidateBatch)
    suspend fun apply(job: ImportJob, decision: SlipDecision)
    fun observeSummary(filter: LedgerFilter): Flow<LedgerSummary>
}
```

`CandidateBatch` มีรายการ URI ที่เปิดได้พร้อม cursor ถัดไป บันทึกคิวและ cursor ในธุรกรรมเดียว ฐานข้อมูลถือ source grant metadata, import jobs, slip evidence, ledger entries, บัญชีของตนเอง, หมวด, แท็ก และกฎจับหมวด เพิ่ม index จากสถานะกับกำหนดเวลา retry สำหรับคิว และจากวันกับสถานะสำหรับหน้าสรุป ภาพหลักฐานอ้างถึง URI ต้นทางหากเข้าถึงได้นาน ผู้ใช้เลือกเก็บสำเนาเข้ารหัสได้ สำหรับ URI จาก Sharesheet ที่ยังต้องอ่านหลังแอปปิด ให้คัดลอกลง staging เข้ารหัสขณะที่ยังมีสิทธิ์และลบเมื่อครบกำหนดหรือทำงานเสร็จตามตัวเลือกที่ตั้งไว้

สมุดกำหนดชนิดรายการเป็นรายจ่าย รายรับ เงินคืน หรือโอนระหว่างบัญชี ยอดรายจ่ายสุทธิรวมรายการรายจ่ายที่ยืนยันแล้วและหักเงินคืนที่ยืนยันแล้วตามวันที่ได้รับคืน ใช้ขอบเขตวันตาม `Asia/Bangkok` ค่าธรรมเนียมที่อยู่คนละช่องกับยอดโอนเก็บเป็นข้อมูลแยกแล้วรวมครั้งเดียวตามชนิดของรายการ ต้นทางที่ตีความค่าธรรมเนียมไม่ชัดเข้ากล่องตรวจ

## การพบไฟล์และการประมวลผล

1. ใช้ต้นแบบ [Phase B](phase-b-prototype/README.md) เจาะให้รู้ก่อนว่า K PLUS และ SCB EASY หรือสองธนาคารที่ครอบครัวใช้ บันทึกภาพจริงไว้ที่ไหน SAF ให้เลือกอัลบั้มและเก็บสิทธิ์ URI ที่ระบบอนุญาต หากอัลบั้มที่ต้องการเลือกไม่ได้ ให้ลอง MediaStore แบบ opt-in โดยจำกัดรายการด้วยชื่ออัลบั้มหรือ path ที่ตั้งไว้ ตรวจสิทธิ์รูปแบบเต็ม บางภาพ หรือถูกถอนทุกครั้งที่กลับเข้าแอป Photo Picker และ Sharesheet ใช้กับรายการที่ผู้ใช้เลือกโดยตรง [SAF](https://developer.android.com/training/data-storage/shared/documents-files) · [สิทธิ์รูปบางส่วน](https://developer.android.com/about/versions/14/changes/partial-photo-video-access) · [Photo Picker](https://developer.android.com/training/data-storage/shared/photopicker)
2. เมื่อเปิดแอป ให้เปิดสมุดจาก Room ทันที แล้วสแกนแบบแบ่งหน้าเบื้องหลัง สำหรับ MediaStore บันทึก volume, version และ generation watermark แยกกัน อ่าน generation ที่เพิ่มขึ้นภายในเพดานที่จับก่อน query และสแกนซ้ำเมื่อ version หรือสิทธิ์เปลี่ยน สำหรับ SAF ใช้ provider query และตัวตนของเอกสาร หาก metadata ไม่สม่ำเสมอ ให้ไล่รายการในโฟลเดอร์ที่อนุญาตและเทียบดัชนีเดิม ใช้ ContentObserver เป็นสัญญาณเสริมเมื่อ provider แจ้งเปลี่ยนแปลง [MediaStore](https://developer.android.com/reference/android/provider/MediaStore)
3. WorkManager ตั้งงานสแกนซ้ำแบบ unique และให้ worker เดียวอ่าน OCR ต่อคิว การสแกนเมื่อเปิดแอปเป็นเส้นทางหลักหลังรีบูตหรือ force stop บนเครื่องที่อยู่ใน Deep sleeping งานอาจรอจนเปิดแอป เมื่อธนาคารไม่ได้สร้างไฟล์ ให้ผู้ใช้แชร์สลิปที่ยังเปิดได้หรือจดเอง [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager) · [Samsung Background usage limits](https://www.samsung.com/us/support/answer/ANS10003442/)
4. ก่อนเข้าโมเดล อ่านชนิดไฟล์และขนาดภาพจริงจาก stream จำกัดจำนวนพิกเซลและการถอดรหัส หมุนตาม orientation ใช้ preprocessing และลำดับ detector → ครอปบรรทัด → recognizer → CTC ตาม pinned runtime รักษาสเกลที่ต้องใช้กับตัวอักษรเล็ก และเก็บตำแหน่งบรรทัดให้ parser ผูกป้าย “จำนวนเงิน” กับบรรทัดตัวเลข ทดสอบตัดขอบและ downscale โดยเทียบกับผลจาก pipeline อ้างอิง ห้ามปล่อยค่าที่ดีขึ้นเฉพาะความเร็วแต่ทำให้ยอดสตางค์อ่านผิด
5. ใช้กฎตามชนิดสลิปและธนาคารเพื่อแยกยอด ค่าธรรมเนียม วันเวลา ผู้รับ ทิศทาง และเลขอ้างอิง เก็บจำนวนเงินเป็น `Long` หน่วยสตางค์ ใช้เวลาในสลิปสำหรับจัดเดือน และเก็บหลักฐานที่มาของเวลาหากต้องให้ผู้ใช้กรอก เมื่อทิศทางไม่ชัด อ่านเจอหลายยอด หรือพบรูปแบบใหม่ ให้เข้ากล่องตรวจ ใช้บัญชีตนเองที่ผู้ใช้ยืนยันเพื่อแยกการโอนระหว่างบัญชีและกันออกจากยอดรายจ่าย การแก้ของผู้ใช้มีผลเหนือการประมวลผลซ้ำ
6. ใช้ SHA-256 ของไฟล์หาใบเดิมที่ถูกแชร์ข้ามช่องทาง ใช้เลขอ้างอิงในขอบเขตของผู้ออกสลิปเมื่อพิสูจน์ความหมายแล้วเพื่อจับภาพที่ถูกบีบอัดซ้ำ รายการที่คล้ายกันเพียงยอด วัน หรือผู้รับส่งเข้ากล่องตรวจ ใช้ unique constraints กับการเขียนผลและปิดงานในธุรกรรมเดียว งานที่ถูกขัดจังหวะกลับมาทำจากสถานะที่ค้างได้ ลองซ้ำแบบจำกัดสำหรับปัญหาชั่วคราว และแสดงเหตุผลกับปุ่มลองใหม่เมื่อไฟล์หายหรือสิทธิ์ถูกถอน

## ความเป็นส่วนตัวและการย้ายเครื่อง

- รุ่นหลักบรรจุโมเดลมากับแอปและไม่มีสิทธิ์ `INTERNET` โดยตรวจ merged manifest ของ APK ที่เผยแพร่ หลีกเลี่ยงการบันทึกยอด ชื่อ เลขอ้างอิง URI และข้อความ OCR ลง log จำกัดรายละเอียดวินิจฉัยไว้ที่จำนวน เวลา เวอร์ชัน และรหัสข้อผิดพลาด
- ใช้กุญแจสุ่มของฐานข้อมูลห่อด้วยกุญแจ Android Keystore เก็บหลักฐานใน app-private storage เมื่อผู้ใช้เลือกเก็บ ปิดการสำรองข้อมูลอัตโนมัติสำหรับสมุด คีย์ และไฟล์ staging ด้วย backup rules ที่ตรวจทั้ง cloud backup และ device-to-device export ตั้งการล็อกแอปด้วย biometrics หรือ PIN ของเครื่องเป็นตัวเลือก [Android Keystore](https://developer.android.com/privacy-and-security/keystore) · [Android backup rules](https://developer.android.com/identity/data/autobackup)
- ส่งออก CSV เฉพาะเมื่อผู้ใช้เลือกและป้องกันสูตรจากช่องข้อความ ใช้ไฟล์ backup มี version, authenticated encryption และ passphrase ที่ย้ายข้ามเครื่องได้ เลือก implementation จากไลบรารีที่ดูแลอยู่และทดสอบออฟไลน์ ตรวจความสมบูรณ์และรุ่นไฟล์ก่อนแทนสมุดปัจจุบัน เก็บสมุดเดิมจนกู้คืนสำเร็จ การกู้คืนให้เชื่อมอัลบั้มใหม่เพราะ URI และสิทธิ์เป็นของอุปกรณ์เดิม

## เกณฑ์ผ่านก่อนปล่อยให้ครอบครัว

วัดกับ Galaxy เครื่องช้าที่สุดในบ้านและเครื่องอีกระดับหนึ่งถ้ามี บันทึกรหัสรุ่น ชิป RAM Android และ One UI รวมถึงเวอร์ชันแอปธนาคาร ใช้สลิปจริงที่เจ้าของอนุญาตในชุดทดสอบส่วนตัว ใช้ข้อมูลสมมติใน GitHub แยกสลิปตามธนาคารและรูปแบบก่อนกันชุดทดสอบ ตรวจเฉลยยอดและทิศทางแยกจากผล OCR ตัวเลขต่อไปนี้เป็นเป้าเสนอสำหรับรับงาน

| สิ่งที่วัด | เป้าและวิธีตัดสิน |
| --- | --- |
| พบภาพใหม่ | อย่างน้อย 20 สลิปใหม่ต่อคู่ธนาคารกับเครื่อง พบ ≥95% ของภาพที่ระบบให้เข้าถึงใน 30 วินาทีหลังเปิดแอป และครบภายใน 2 นาทีหลังสแกนซ้ำ รายงานจำนวนธุรกรรมที่ธนาคารไม่สร้างภาพแยก |
| แม่นเฉพาะข้อมูลที่ใช้จด | ใช้ชุดกันไว้ ≥300 สลิปจากรูปแบบที่จะรับรอง รายงานจำนวนที่จดอัตโนมัติและจำนวนที่ส่งตรวจ แยก exact match ยอดสตางค์ ทิศทาง วันเวลา ธนาคาร และผู้รับ เป้าจดอัตโนมัติ ≥90% ของรูปแบบที่รับรอง และพบยอดหรือทิศทางผิดในรายการที่จดอัตโนมัติ 0 ครั้งในชุดทดสอบ |
| ยอดรวมและซ้ำ | เทียบสมุดกับยอดอ้างอิงครบทุกสตางค์สำหรับค่าใช้จ่าย รายรับ โอนบัญชีตนเอง คืนเงิน และแก้หมวด ทดสอบแชร์ซ้ำ นำเข้าซ้ำ ฆ่าโปรเซสคั่นระหว่าง OCR กับ commit และอัปเดตแอป |
| ความเร็วและทรัพยากร | เป้าหน้าสมุดพร้อมใช้งาน cold start p95 ≤1.5 วินาที และ OCR warm p95 ≤2 วินาทีต่อใบที่รูปแบบรับรอง บันทึก cold OCR, p50/p95, peak PSS, เวลา scan, decode, detector, recognizer, การใช้แบตและความร้อน ต่อเนื่อง 100 ใบบนเครื่องต่ำสุด |
| สิทธิ์และการกู้คืน | ผ่านโหมดเครื่องบิน ปฏิเสธ/ถอนสิทธิ์ เลือกบางรูป ย้ายไฟล์ force stop รีบูต ประหยัดแบต พื้นที่ไม่พอ backup ผิดรหัส และกู้คืนข้ามเครื่องโดยยอดตรงทุกสตางค์ |

เริ่มด้วย OCR CPU ค่าเริ่มต้น เก็บ session เดิมในช่วง batch จำกัดงานพร้อมกันหนึ่งงาน แล้วทดลอง thread count, batching ของ crop และ XNNPACK เฉพาะเมื่อ operator รองรับบนเครื่องจริง เทียบผลระดับช่องข้อมูลกับ pipeline รุ่นเดิมทุกครั้ง เลือกค่า default จากความแม่นของยอด p95 หน่วยความจำ และแบตบนเครื่องช้าที่สุด ค่อยเพิ่ม GPU หรือ NPU backend เมื่อให้ผลที่วัดซ้ำได้ในรุ่นที่ใช้จริง [ONNX Runtime Mobile](https://onnxruntime.ai/docs/tutorials/mobile/)

## ลำดับสร้างและแจก

| ขั้น | ผลงานที่ตรวจได้ |
| --- | --- |
| 1 · พิสูจน์ช่องทางรูป | ใช้ APK Phase B กับ Galaxy จดผลจากสองธนาคารจริง เลือกทางอ่านสำหรับแต่ละอัลบั้ม และเก็บข้อมูลฐานว่าทางเลือกไหนต้องกดแชร์ |
| 2 · พิสูจน์โมเดล | ล็อก commit และ checksum สร้าง fixture ผล OCR จาก runtime อ้างอิง รัน ONNX Android แบบเครื่องบินกับสลิปที่มีทศนิยมและตัวอักษรไทย บันทึกเวลาและฟิลด์ที่ผิด |
| 3 · สร้างเส้นทางครบหนึ่งสาย | สร้างโปรเจกต์ Gradle และทางเดินจาก Share → OCR → ตรวจ → Room → สรุป เพิ่ม SAF/MediaStore จากผลข้อ 1 และป้องกันซ้ำ |
| 4 · ทำรุ่นครอบครัว | เพิ่มจดเอง หมวด ตัวกรอง backup/restore ทดสอบ migration และ screen reader ให้ครอบครัวใช้ข้อมูลของตัวเองก่อนติดป้ายรุ่นเสถียร |
| 5 · เผยแพร่ | ตั้ง GitHub สาธารณะพร้อม README ไทย คู่มือ build และตาราง Galaxy/ธนาคารที่ทดสอบแล้ว เสนอ Apache-2.0 สำหรับโค้ดของโครงการ พร้อม third-party notices ตามต้นทาง ใช้ Actions รัน build, lint, unit tests และ schema migration ตรวจไลบรารี native ทุกตัวใน APK บนระบบ 16 KB แล้วเซ็น release ด้วยคีย์ที่เก็บแยกจาก Git |

สำหรับเครื่องครอบครัวในไทย ใช้บัญชี Android Developer Console แบบ Limited Distribution ฟรีสำหรับอุปกรณ์ที่อนุญาตสูงสุด 20 เครื่อง ลงทะเบียน package name และส่งคำเชิญของระบบ จากนั้นแจก APK ที่เซ็นแล้ว บันทึก checksum และวิธีอัปเดตกับแต่ละ release ตรวจการติดตั้งบน One UI จริงเพราะ Samsung Auto Blocker จัดการสิทธิ์ติดตั้ง APK จากภายนอกแยกจากการลงทะเบียน Android ผู้ใช้ GitHub คนอื่นเข้าถึงซอร์สและสร้างแอปเองได้ตามเงื่อนไขของ Android สำหรับเครื่องตนเอง ใช้ runner มาตรฐานของ GitHub Actions สำหรับ CI สาธารณะที่ไม่มีค่ารัน [Android Limited Distribution](https://developer.android.com/developer-verification/guides/limited-distribution) · [Samsung Auto Blocker](https://www.samsung.com/us/support/answer/ANS10003636/) · [GitHub Releases](https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases) · [GitHub Actions billing](https://docs.github.com/en/billing/concepts/product-billing/github-actions)

สถานะเริ่มต้นมีต้นแบบเลือกโฟลเดอร์และ APK ทดลองแล้ว ผลการพบสลิปจากธนาคารจริง การอ่าน OCR บน Galaxy และการติดตั้ง release แบบจำกัดบน One UI ยังต้องวัด รายงานผลตามเครื่อง แอปธนาคาร และรุ่นของโมเดลที่ใช้ในแต่ละครั้ง [สถานะ Phase B](phase-b-prototype/README.md) · [บันทึกการค้นคว้า](ANDROID-RESEARCH.md)
