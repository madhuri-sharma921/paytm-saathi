#!/usr/bin/env bash
# Builds web/dist/Saathi-demo.html: the Kotlin engine compiled to JavaScript and inlined into one file.
# Needs kotlinc 2.0.x on PATH (https://github.com/JetBrains/kotlin/releases) and python3.
set -euo pipefail
cd "$(dirname "$0")"
KOTLIN_HOME="${KOTLIN_HOME:-$(dirname "$(dirname "$(readlink -f "$(which kotlinc-js)")")")}"
rm -rf build && mkdir -p build dist
kotlinc-js -language-version 1.9 -libraries "$KOTLIN_HOME/lib/kotlin-stdlib-js.klib" \
  -ir-output-dir "$PWD/build" -ir-output-name saathi -Xir-produce-js -Xir-dce -module-kind plain -main noCall \
  ../app/src/main/java/com/saathi/core/*.kt kotlin-js/JsApi.kt
python3 - <<'PY'
js = open('build/saathi.js', encoding='utf-8').read().replace('</script', '<\\/script')
html = open('src/index.template.html', encoding='utf-8').read().replace('/*SAATHI_JS*/', js)
open('dist/Saathi-demo.html', 'w', encoding='utf-8').write(html)
print('built dist/Saathi-demo.html', len(html) // 1024, 'KB')
PY
