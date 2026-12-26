# Sifr — صِفر

تطبيق Android أصلي (Native) مبني بلغة Kotlin وJetpack Compose، يتيح لشخصين إنشاء ومشاركة ومزامنة قائمة سجلات محلية (اسم الأم، اسم الشخص المرتبط بها، وملاحظة اختيارية) عبر **Bluetooth Classic RFCOMM** مباشرةً، دون أي خادم أو استضافة أو اتصال بالإنترنت.

## المميزات الأساسية

- **واجهة عربية RTL كاملة** بطابع Minimalist Premium Editorial مع خط **IBM Plex Sans Arabic** المضمّن محليًا (يعمل بالكامل دون إنترنت).
- **وضعان داكن ونهاري** وفق لوحة الألوان المحددة، مع دعم التبديل الفوري ومتابعة وضع النظام (`SYSTEM` / `DARK` / `LIGHT`).
- **قاعدة بيانات Room محلية** مع بحث فوري آمن (مع معالجة أحرف wildcard في `LIKE`)، فلترة، وترتيب بالترتيب الأبجدي العربي (`Collator`).
- **مزامنة حقيقية ثنائية الاتجاه عبر Bluetooth Classic RFCOMM**:
  - وضع الاستقبال (Hosting) ووضع الاتصال (Client).
  - مصادقة متبادلة بين الجهازين قبل تبادل أي سجل باستخدام **ECDH (`secp256r1`) + ECDSA-SHA256 + HKDF-SHA256 + HMAC-SHA256**.
  - التحقق المرئي من رمز أمان من 6 أرقام (SAS) عند الاقتران الأول، وتثبيت البصمة للجهازين الموثوقين (حد أقصى جهازين).
  - تشفير جميع حزم المزامنة بعد المصادقة باستخدام **AES-256-GCM** مع عداد تسلسلي يمنع إعادة التشغيل (Replay) أو التلاعب.
  - دمج آمن داخل Room Transaction دون مسح أو استبدال قاعدة البيانات.
- **حذف آمن عبر Tombstones** حتى تنتقل عمليات الحذف بين الجهازين ولا تعود السجلات المحذوفة للظهور.
- **نسخ احتياطي واستعادة حقيقية عبر Android Storage Access Framework (SAF)**:
  - بدون صلاحيات تخزين عامة غير ضرورية.
  - ملفات `.sifr` بصيغة JSON منظمة ومشفرة باستخدام **PBKDF2-HMAC-SHA256 (210,000 دورة) + AES-256-GCM**.
  - لا تُخزَّن أي مفاتيح تشفير أو كلمات مرور داخل الكود أو المستودع.
  - تحقق كامل من Schema وSHA-256 وعرض معاينة وتأكيد قبل الدمج.

## قاعدة حل التعارضات (Conflict Resolution)

يُطبَّق [`ConflictResolver.kt`](app/src/main/java/com/sifr/app/data/sync/ConflictResolver.kt) بنفس الطريقة الحتمية على الجهازين:

1. **UUID جديد**: يُدرج السجل مباشرة بحالة `SYNCED`.
2. **محتوى متطابق**: عملية لا أثر لها (Idempotent No-Op) وتُعلَّم `SYNCED`.
3. **أولوية المراجعة السببية (`revision`)**: كل تعديل أو حذف محلي يرفع قيمة `revision` منطقيًا (على غرار Lamport Clock)، فتفوز المراجعة الأعلى حتى لو اختلفت ساعات الهاتفين.
4. **تعارض متزامن عند نفس `revision`**:
   - **فوز الـ Tombstone**: إذا كان أحد الطرفين محذوفًا والآخر نشطًا، يفوز الحذف لمنع إعادة إحياء السجلات المحذوفة.
   - إذا تساوت حالة الحذف، يفوز الطابع الزمني الأحدث (`updatedAt`).
   - إذا تساوى الوقت أيضًا، يُكسر التعادل حتميًا بمقارنة `deviceId` لضمان تطابق النتيجة على الجهازين.

## القيود الأمنية لـ Bluetooth Classic وكيف تمت معالجتها

- بروتوكول Bluetooth Classic التقليدي معروف بمحدودياته (مثل ضعف بعض أنماط الاقتران القديم أو احتمالية هجمات MITM/KNOB عند الاعتماد على تشفير النظام وحده).
- يعالج **صِفر** ذلك بإضافة طبقة أمن مستقلة فوق RFCOMM:
  - مصادقة متبادلة بمفاتيح **EC P-256** (مخزنة في `AndroidKeyStore`).
  - اتفاق مفتاح جلسة مؤقت (Forward Secrecy) عبر **ECDH**.
  - تحقق مرئي من رمز **SAS** مكوّن من 6 أرقام على الجهازين في الاقتران الأول.
  - تشفير وتوثيق كل رسالة بـ **AES-256-GCM** وربطها بالاتجاه ورقم التسلسل.
- **قيود Android**: يتطلب البحث عن الأجهزة في Android 8–11 صلاحية `ACCESS_FINE_LOCATION` وفق سياسة النظام، بينما في Android 12+ يستخدم التطبيق فقط `BLUETOOTH_CONNECT` و`BLUETOOTH_SCAN` مع `neverForLocation`. كما يجب تفعيل البلوتوث عبر حوار Android الرسمي من قِبل المستخدم.

## بناء APK والحصول عليه عبر GitHub Actions

المشروع مجهز بـ Gradle Wrapper وملف GitHub Actions في `.github/workflows/build-apk.yml`.

1. ارفع المشروع إلى مستودع GitHub (لا توجد أي أسرار أو مفاتيح خاصة داخل المستودع).
2. عند الدفع (`push`) إلى الفرع `main` أو `master` (أو التشغيل اليدوي عبر `Run workflow`):
   - يشغل GitHub Actions جميع اختبارات الوحدات وقاعدة البيانات (`./gradlew testDebugUnitTest`).
   - يبني ملف APK التجريبي القابل للتثبيت (`./gradlew assembleDebug`).
3. بعد اكتمال العملية:
   - افتح تبويب **Actions** في المستودع.
   - اختر آخر تشغيل ناجح.
   - نزّل الملف المضغوط **`Sifr-Debug-APK`** من قسم **Artifacts**.
   - فك الضغط وثبّت ملف `app-debug.apk` على الجهازين.

### بناء Release لاحقًا

تم إعداد `isMinifyEnabled = true` و`isShrinkResources = true` مع قواعد ProGuard لـ Kotlin Serialization وRoom وإزالة السجلات، ودون تضمين أي مفتاح توقيع في المستودع. لبناء نسخة Release موقعة في CI، أضف keystore الخاص بك عبر GitHub Secrets فقط.

## هيكل المشروع

```text
app/src/main/java/com/sifr/app/
  core/          (constants, security, utils, validation)
  data/          (local/database, dao, entities, datastore, backup, sync, repository)
  domain/        (models, repository, usecases)
  bluetooth/     (connection, protocol, authentication)
  di/            (Hilt modules)
  presentation/  (navigation, theme, components, screens)
```

## الاختبارات

يضم المشروع اختبارات فعلية في `app/src/test/java/com/sifr/app/`:
- `RecordValidatorTest`: التحقق من المدخلات وتنظيف النص ومكافحة Path Traversal.
- `ConflictResolverTest`: حل التعارضات، اختلاف الساعات، Tombstones، والـ Idempotency.
- `BackupSerializerTest`: التشفير وفك التشفير، رفض كلمة المرور الخاطئة أو الملف المعدّل أو المعرّفات المكررة.
- `BluetoothProtocolAuthTest`: مصادقة ECDH/ECDSA/SAS كاملة، رفض SAS، وحدود الإطارات.
- `SyncEngineIntegrationTest`: مزامنة ثنائية الاتجاه كاملة بين جهازين، حذف وتعديل، وانقطاع الاتصال منتصف المزامنة.
- `RoomDatabaseTest`: اختبارات Room DB حقيقية عبر Robolectric تشمل CRUD والبحث الآمن وTombstones.
- `BluetoothPermissionHelperTest`: التحقق من صلاحيات Bluetooth حسب إصدار Android.
