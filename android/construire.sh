#!/bin/bash
# Usage : SDK=/chemin/sdk CLE=/chemin/cle.jks MDP=... ./construire.sh   (la clé ne doit jamais aller sur GitHub)
set -e
BT=$SDK/android-14 J=$SDK/android-34/android.jar O=${SORTIE:-/tmp/mamie-apk}
rm -rf $O; mkdir -p $O/gen $O/cls $O/dex
$BT/aapt2 compile --dir res -o $O/res.zip
$BT/aapt2 link -I $J --manifest AndroidManifest.xml --java $O/gen -o $O/base.apk $O/res.zip
javac -nowarn --release 11 -cp $J -d $O/cls $(find src $O/gen -name '*.java')
$BT/d8 --release --min-api 26 --lib $J --output $O/dex $(find $O/cls -name '*.class')
(cd $O/dex && zip -q ../base.apk classes.dex)
$BT/zipalign -f 4 $O/base.apk $O/aligne.apk
$BT/apksigner sign --ks $CLE --ks-pass pass:$MDP --out $O/widgets-mamie.apk $O/aligne.apk
$BT/apksigner verify --verbose $O/widgets-mamie.apk | head -4
