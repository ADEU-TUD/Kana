# Lizenzbedingungen

Diese Bedingungen gelten für den Harness „Kana“ (dieses Repository) und für die beiden von uns trainierten Modelle
**Kana Namensschutz** (`lora-namensschutz-pytales.*`) und **Kana Befehle** (`lora-befehle-pytales.*`) – bis 1.0.77 „Lora …“; die Dateinamen bleiben. Urheber:
PyTales / Dominik Töpper.

**Copyright © 2026 PyTales / Dominik Töpper. Alle Rechte vorbehalten. All rights reserved.**

Kana ist **keine Open-Source-Software**. Dass der Quellcode öffentlich einsehbar ist, räumt keine Nutzungsrechte daran ein.

## 1. Alle Rechte vorbehalten
Alle Rechte am Quellcode, an den Modellen, Texten, Grafiken und an der Dokumentation bleiben beim Urheber. Ohne seine
vorherige schriftliche Genehmigung ist es insbesondere nicht gestattet, sie ganz oder in Teilen

- zu kopieren, zu verändern, zu übersetzen oder in andere Projekte zu übernehmen,
- in originaler oder abgeänderter Form weiterzugeben, zu veröffentlichen oder auf anderen Plattformen bereitzustellen,
- zu verkaufen, unterzulizenzieren oder kommerziell zu verwerten.

Unberührt bleiben gesetzlich zwingende Rechte und die Rechte, die die Nutzungsbedingungen von GitHub für öffentliche
Repositories einräumen (Ansehen und Forken innerhalb von GitHub).

Anfragen für Genehmigungen: dominik.toepper@tu-dresden.de

## 2. Nutzung der fertigen App
Die vom Urheber veröffentlichten, fertigen Versionen von Kana und die beiden Modelle dürfen in unveränderter Form
kostenlos heruntergeladen, installiert und mit Kana benutzt werden. Weitere Rechte sind damit nicht verbunden; ein
Anspruch auf künftige Versionen oder deren kostenlose Bereitstellung besteht nicht.

## 3. Bestandteile Dritter
Die Bedingungen in den Abschnitten 1 und 2 gelten für die Arbeit von PyTales: den eigenen Code, die eigenen Änderungen und die daraus
entstandenen Werke als Ganzes. Bestandteile Dritter bleiben unter ihren eigenen Lizenzen; deren Rechte werden durch diese
Bedingungen weder eingeschränkt noch erweitert.

- **Basismodelle**: Kana Namensschutz beruht auf `deepset/gbert-base` von deepset GmbH (MIT-Lizenz), Kana Befehle auf
  `distilbert/distilbert-base-german-cased` von Hugging Face (Apache License 2.0). Beide Basismodelle wurden von uns
  feinabgestimmt und verändert. Die Lizenztexte der Basismodelle liegen den Modellkarten und den Modelldateien bei
  (`tools/pii/modell/LIZENZ-gbert-base.txt`, `tools/befehle/modell/LIZENZ-distilbert-base-german-cased.txt`). Die
  unveränderten Basismodelle können weiterhin nach deren Lizenz genutzt werden. Die Urheber der Basismodelle haben Kana
  Namensschutz und Kana Befehle weder geprüft noch gebilligt.
- **Bibliotheken und weitere Modelle** (z. B. Compose, JNA, sherpa-onnx, ONNX Runtime, YuNet): unter ihren eigenen
  Lizenzen, wie sie mit ihnen ausgeliefert werden. Für das Server-Terminal: JediTerm (JetBrains, wahlweise LGPL-3.0 oder
  Apache-2.0 – genutzt unter **Apache-2.0**) und Apache MINA SSHD (Apache-2.0), beide unverändert; Hinweise und
  Lizenztext in `desktop/src/main/resources/lizenzen/`.

## 4. Gewährleistung
Harness und Modelle werden ohne Gewähr bereitgestellt. Die Modelle können Fehler machen (übersehene oder fälschlich
ersetzte Namen, falsch erkannte Befehle); im Zweifel prüft ein Mensch das Ergebnis.
