#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
d="$(mktemp -d)"; trap 'rm -rf "$d"' EXIT
src=app/src/main/java/ir/parsvoice/ime
javac -encoding UTF-8 -d "$d" "$src"/{ClipboardHistory,FindReplace,DictationText,SpeechSegments,BackupCodec,TypingTools,UpdatePolicy,DictationAudioPolicy,FastTouch,NumberLayout,Lexicon,LearningModel,ShortcutBook,InlineDictation,AlternativeGrid,KeyAlternatives,EmailMemory,WordDeletion,LearnedEntry,SilenceStop,VoiceModelPolicy,ModelArchive,VoiceWords,VoiceLexicon}.java tests/*.java
for test in RemainingFeaturesTest BackupCodecTest TypingToolsTest WordDeletionTest EmailMemoryTest UpdatePolicyTest DictationAudioPolicyTest FastTouchTest NumberLayoutTest CorrectionMemoryTest InlineDictationTest AlternativeGridTest KeyAlternativesTest LexiconTest PersonalLearningTest LearnedManagementTest SilenceStopTest VoiceModelPolicyTest VoiceWordsTest; do
  echo "=== $test ==="
  java -cp "$d" "ir.parsvoice.ime.$test" app/src/main/assets/lexicon-fa.tsv.gz app/src/main/assets/lexicon-en.tsv.gz
done

