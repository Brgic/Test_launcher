#!/bin/bash
# Lumen Bridge auf dem Pi aktualisieren: CEC über cec-ctl statt cec-client.
# Aufruf auf dem Pi:  curl -fsSL https://raw.githubusercontent.com/Brgic/Test_launcher/main/tools/lumen-bridge/update.sh | sudo bash
set -e
URL=https://raw.githubusercontent.com/Brgic/Test_launcher/main/tools/lumen-bridge/bridge.py
echo "1/3 cec-ctl installieren …"
apt-get install -y -qq v4l-utils >/dev/null || { apt-get update -qq && apt-get install -y -qq v4l-utils >/dev/null; }
echo "2/3 Bridge laden …"
install -d /opt/lumen-bridge
curl -fsSL "$URL" -o /opt/lumen-bridge/bridge.py.new
python3 -m py_compile /opt/lumen-bridge/bridge.py.new
[ -f /opt/lumen-bridge/bridge.py ] && cp /opt/lumen-bridge/bridge.py /opt/lumen-bridge/bridge.py.bak
mv /opt/lumen-bridge/bridge.py.new /opt/lumen-bridge/bridge.py
chmod 755 /opt/lumen-bridge/bridge.py
echo "3/3 Dienst neu starten …"
systemctl restart lumen-bridge.service
sleep 3
systemctl is-active lumen-bridge.service
ls -l /dev/cec0 2>/dev/null || echo "WARNUNG: /dev/cec0 fehlt – ist das HDMI-Kabel zum TV eingesteckt?"
cec-ctl -d /dev/cec0 2>&1 | grep -E 'Physical Address|Logical Address|OSD' || true
echo "Fertig."
