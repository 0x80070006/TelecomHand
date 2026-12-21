#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
INSTALL_DIR="$HOME/.local/share/telecomhand"
SERVICE_FILE="/etc/systemd/system/telecomhand.service"
GAMEPAD_SERVICE_FILE="/etc/systemd/system/telecomhand-gamepad.service"
CURRENT_USER="$(id -un)"
CURRENT_UID="$(id -u)"

echo "Installation de TelecomHand pour Raspberry Pi…"
sudo apt-get update
sudo apt-get install -y python3-venv python3-tk scrot python3-evdev grim wtype pulseaudio-utils playerctl python3-gi gir1.2-gtk-3.0 gir1.2-gtklayershell-0.1
mkdir -p "$INSTALL_DIR"
cp "$SCRIPT_DIR/../telecomhand_client.py" "$INSTALL_DIR/telecomhand_client.py"
cp "$SCRIPT_DIR/telecomhand_gamepad.py" "$INSTALL_DIR/telecomhand_gamepad.py"
cp "$SCRIPT_DIR/telecomhand_gamepad_panel.py" "$INSTALL_DIR/telecomhand_gamepad_panel.py"
# La configuration de la manette se personnalise : une mise à jour ne l'écrase pas.
[ -f "$INSTALL_DIR/gamepad.json" ] || cp "$SCRIPT_DIR/gamepad.json" "$INSTALL_DIR/gamepad.json"
python3 -m venv --system-site-packages "$INSTALL_DIR/.venv"
"$INSTALL_DIR/.venv/bin/pip" install --upgrade pip
# Versions figées : une mise à jour n'installe pas une version de paquet non testée.
"$INSTALL_DIR/.venv/bin/pip" install -r "$SCRIPT_DIR/../requirements.txt"

# Redémarrer et éteindre depuis la télécommande, sans donner tout sudo à l'agent.
SUDOERS_FILE="/etc/sudoers.d/telecomhand"
SUDOERS_TMP="$(mktemp)"
printf '%s ALL=(root) NOPASSWD: /usr/bin/systemctl reboot, /usr/bin/systemctl poweroff\n' "$CURRENT_USER" > "$SUDOERS_TMP"
if sudo visudo -cf "$SUDOERS_TMP" >/dev/null; then
    sudo install -m 0440 -o root -g root "$SUDOERS_TMP" "$SUDOERS_FILE"
else
    echo "Règle sudoers invalide : redémarrage et extinction à distance indisponibles." >&2
fi
rm -f "$SUDOERS_TMP"

sudo groupadd -f input
sudo usermod -aG input "$CURRENT_USER"
echo 'KERNEL=="uinput", GROUP="input", MODE="0660"' | sudo tee /etc/udev/rules.d/90-telecomhand-uinput.rules >/dev/null
sudo udevadm control --reload-rules
sudo udevadm trigger --name-match=uinput || true
sudo chgrp input /dev/uinput
sudo chmod 0660 /dev/uinput

sed -e "s|__HOME__|$HOME|g" -e "s|__USER__|$CURRENT_USER|g" -e "s|__UID__|$CURRENT_UID|g" \
    "$SCRIPT_DIR/telecomhand.service" | sudo tee "$SERVICE_FILE" >/dev/null
sed -e "s|__HOME__|$HOME|g" -e "s|__USER__|$CURRENT_USER|g" -e "s|__UID__|$CURRENT_UID|g" \
    "$SCRIPT_DIR/telecomhand-gamepad.service" | sudo tee "$GAMEPAD_SERVICE_FILE" >/dev/null
systemctl --user disable --now telecomhand.service 2>/dev/null || true
sudo systemctl daemon-reload
sudo systemctl enable --now telecomhand.service
sudo systemctl enable telecomhand-gamepad.service
sudo systemctl restart telecomhand-gamepad.service

IP_ADDRESS="$(hostname -I | awk '{print $1}')"
echo
echo "=========================================================="
echo " TELECOMHAND EST INSTALLE"
echo " Dans l'app, ajoutez l'adresse IP : $IP_ADDRESS"
echo " Port : 45870   Code : voir $INSTALL_DIR/config.json"
echo "=========================================================="
echo "Diagnostic : systemctl status telecomhand"
echo "Manette DualShock 4 : systemctl status telecomhand-gamepad (voir LISEZ-MOI.md)"
