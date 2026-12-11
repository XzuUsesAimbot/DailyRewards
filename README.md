 <div align="center">

<img src="assets/banner.png" alt="DailyRewards Banner" width="100%">

# DailyRewards

**Reward loyalty. Build streaks.**

A customizable Minecraft daily rewards plugin designed to encourage player engagement through daily rewards, streak progression and animated interfaces.

![Version](https://img.shields.io/badge/Version-1.3.1-gold)
![Paper](https://img.shields.io/badge/Paper-1.21.11-blue)
![Java](https://img.shields.io/badge/Java-21-orange)
![License](https://img.shields.io/badge/License-GPL--3.0-green)

[Download](../../releases/latest) • [Features](#features) • [Installation](#installation) • [Commands](#commands)

</div>

---

## Overview

DailyRewards provides Minecraft servers with a visually appealing and customizable daily reward system.

Players can collect rewards, progress through a seven-day reward cycle and unlock their grand reward through consecutive claims.

Developed by **XzuDev**.

## Features

- Customizable daily rewards
- Seven-day reward streak system
- Animated RGB gradient item names
- Premium inventory GUI
- Special Day 7 grand reward
- Configurable reward materials and quantities
- Live cooldown countdowns
- Reward sounds and particle effects
- Persistent player progression
- Duplicate claim protection
- Full inventory protection
- Permission-based administration
- Configuration reload support
- Configurable visual effects

## Gameplay Showcase



https://github.com/user-attachments/assets/1eecd27d-70a8-4f2d-90f5-bcbc19ba8784



### Daily Rewards Menu

<img src="assets/rewards-menu.png" width="75%">

### Claimable Reward

<img src="assets/claimable-reward.png" width="75%">

### Claimed Reward

<img src="assets/claimed-reward.png" width="75%">

### Grand Reward

<img src="assets/grand-reward.png" width="75%">

## Installation

1. Download the latest JAR from the Releases section.
2. Place the JAR inside your server's `plugins` folder.
3. Restart your Minecraft server.
4. Customize the generated `plugins/DailyRewards/config.yml` file.
5. Use `/daily reload` to reload the configuration.

## Commands

| Command | Description |
|---|---|
| `/daily` | Opens the daily rewards menu |
| `/dailyrewards` | Opens the daily rewards menu |
| `/daily reload` | Reloads the configuration |
| `/dailyrewards reload` | Reloads the configuration |

## Permissions

| Permission | Description | Default |
|---|---|---|
| `dailyrewards.claim` | Access daily rewards | Everyone |
| `dailyrewards.admin.reload` | Reload the plugin | Operators |

## Configuration

DailyRewards allows server administrators to customize:

- Reward materials and quantities
- Reward cooldowns
- Streak progression
- Messages and GUI appearance
- Animation colors and speed
- Sounds and particle effects

The normal daily reward cooldown is 86,400 seconds.

## Requirements

| Requirement | Version |
|---|---|
| Minecraft Server | Paper 1.21.11 |
| Java | Java 21 |
| Build Tool | Maven |

## Build from Source

Clone the repository and execute:

```bash
mvn clean package
```

The compiled JAR will be generated inside the `target` directory.

## Testing

DailyRewards has been manually tested on Paper 1.21.11, including reward claiming, streak progression, inventory protection, permission checks and persistence across server restarts.

Large-scale stress testing and automated test coverage have not yet been completed.

## Support

Found a bug or have a feature suggestion?

Please open an issue through the GitHub Issues section.

## License

DailyRewards is licensed under the GNU General Public License v3.0.

See the [LICENSE](LICENSE) file for details.

---

<div align="center">

<img src="assets/logo.png" width="150">

**Developed by XzuDev**

Independent Minecraft Plugin Development

</div>
