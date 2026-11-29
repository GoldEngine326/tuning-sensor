# Tuning Sensor

Aplikacja na Androida: społecznościowa baza pinoutów i charakterystyk czujników
oraz sterowników silnika (ECU / Standalone) dla tunerów.

## Jak to działa

- Każdy zalogowany (konto Google) może przeglądać bazę.
- Zwykły użytkownik nie zmienia bazy bezpośrednio: wysyła propozycję dodania,
  zmiany lub usunięcia czujnika.
- Tylko administrator zatwierdza albo odrzuca propozycje i może sam zmieniać bazę.
  Pilnują tego reguły bezpieczeństwa Firestore (`firestore.rules`), a nie tylko aplikacja.

## Technologie

Kotlin, Jetpack Compose (Material 3), Firebase Auth + Firestore, Coil.

## Wydanie nowej wersji

Wypchnięcie tagu `vX.Y` (np. `v4.2`) uruchamia GitHub Actions
(`.github/workflows/build-apk.yml`), które budują APK i dołączają go do wydania
na GitHubie jako `TuningSensor-latest.apk`. Aplikacja sama sprawdza najnowsze
wydanie i proponuje aktualizację.

## Testy reguł bezpieczeństwa

Wymagają Node.js i Javy:

```
npm install
npm run test:rules
```

## Wdrożenie reguł do Firebase

```
npx firebase deploy --only firestore:rules --project <id-projektu>
```
