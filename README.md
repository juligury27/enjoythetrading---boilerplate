# EnjoyTheTrading

A secure, intuitive trading mod for Minecraft Forge 1.20.1 that enables players to trade items and coins safely.

## Features

### 🔒 Secure Trading System
- **Atomic transactions** with full rollback support
- **Automatic cleanup** on player disconnect/respawn
- **Server-side validation** prevents cheating and duplication
- **Timeout handling** prevents ghost trades

### 🎮 User-Friendly Interface
- **Clean GUI** with integrated hotbar selection
- **Real-time sync** between trading partners
- **Visual feedback** for all actions
- **Intuitive controls** familiar to Minecraft players

### 💰 Economy Integration
- **Flexible economy support** via reflection
- **Graceful fallback** when no economy mod present
- **Configurable XP rewards** for completed trades
- **Transaction logging** with reason tracking

### ⚡ Performance & Reliability
- **Lightweight packet system** (only 3 packet types)
- **Concurrent-safe** trade management
- **Memory leak prevention** with automatic cleanup
- **Best practices** architecture with clean separation

## Commands

### Player Commands
- `/etrade request <player>` - Send trade request
- `/etrade accept <player>` - Accept trade request
- `/etrade status` - Check if in trade
- `/etrade balance` - Show coin balance (if economy available)
- `/etrade ready` - Toggle ready state
- `/etrade confirm` - Execute trade (initiator only)
- `/etrade cancel` / `/etrade leave` - Cancel trade
- `/etrade info` - Show detailed trade information

### Testing Commands (when no GUI available)
- `/etrade additem <slot> <count>` - Add held item to trade slot
- `/etrade removeitem <slot>` - Remove item from trade slot
- `/etrade setcoins <amount>` - Set coins to trade

### Admin Commands
- `/etrade setxp <amount>` - Set XP reward per trade (0-1000, requires OP level 2)

## Installation

1. Download the latest release from [Releases](../../releases)
2. Place `enjoythetrading-X.X.X.jar` in your `mods/` folder
3. Start your server/client
4. Configure XP rewards with `/etrade setxp <amount>`

## Usage

### Basic Trading
1. **Prepare items** in your hotbar (slots 1-9)
2. **Send request**: `/etrade request <player>`
3. **Accept trade**: Other player uses `/etrade accept <yourname>`
4. **GUI opens automatically** for both players
5. **Select items**: Click hotbar items to select, then click trade slots
6. **Set coins**: Enter amount if economy is available
7. **Ready up**: Both players click Ready
8. **Confirm**: Initiator clicks Confirm to execute

### GUI Controls
- **Click hotbar item** → Select for trading
- **Left-click trade slot** → Add selected item (full stack)
- **Right-click trade slot** → Add 1 of selected item OR remove half
- **Left-click filled slot** → Clear slot (no item selected)

## Technical Details

### Architecture
- **Clean separation** between client/server code
- **Event-driven** trade lifecycle management
- **Atomic execution** with comprehensive rollback
- **Reflection-based** economy integration

### Compatibility
- **Minecraft**: 1.20.1
- **Forge**: 47.4.6+
- **Economy Mods**: Any with standard API patterns
- **Server/Client**: Full multiplayer support

### Development
- Built with **best practices** and **defensive programming**
- **Extensive validation** and **error handling**
- **Clean code** with comprehensive documentation
- **Test-driven** development approach

## Economy Integration

The mod automatically detects economy systems using reflection:
```java
com.example.examplemod.economy.EconomyData
```

For development/testing, it includes a dummy economy provider.

## Configuration

### XP Rewards
Set experience points awarded for completing trades:
```
/etrade setxp 10  // 10 XP per trade
/etrade setxp 0   // Disable XP rewards
```

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes with tests
4. Submit a pull request

## License

[Add your license here]

## Credits

Built with **Claude Code** for reliable, secure player-to-player trading.

---

## Development Notes

### Command Testing Flow
```bash
# Player A
/etrade request PlayerB
/etrade additem 0 10    # Add 10 items to slot 0
/etrade setcoins 50     # Offer 50 coins
/etrade ready           # Mark ready
/etrade confirm         # Execute (initiator only)

# Player B  
/etrade accept PlayerA
/etrade additem 1 5     # Add 5 items to slot 1
/etrade ready           # Mark ready
```

### Architecture Overview
```
Client GUI ←→ Packets ←→ TradeManager ←→ TradeExecution
     ↓             ↓           ↓              ↓
  TradeScreen   Network   Trade State    Economy API
```

