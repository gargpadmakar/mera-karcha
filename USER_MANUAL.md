# Mera Karcha — User Manual

Welcome to **Mera Karcha**, your private, 100% offline personal expense tracker designed for effortless daily logging and clear monthly insights in Indian Rupees (`₹`).

---

## 1. Getting Started

- **First Launch**: Mera Karcha opens cleanly with `₹0` spent and a set of 9 default categories (**Food**, **Travel**, **Groceries**, **Bills**, **Shopping**, **Rent**, **Health**, **Entertainment**, **Other**) — no sample transactions are added automatically.
- **Adding Your First Spend**: Tap the central **+** button to record your first real transaction immediately, or optionally load demo entries anytime via **Settings -> Ledger Data -> Load Sample Data**.

---

## 2. Navigation & Responsive Layout

Mera Karcha adapts automatically to your screen size and orientation:
- **Phones (Portrait)**: Use the floating pill navigation bar at the bottom (**Home**, **Stats**, central **+** button, **Search**, **Settings**).
- **Tablets, Foldables & Landscape**: The navigation switches to a sleek **Side Rail** on the left, and screens expand into comfortable two-pane layouts so you can view summaries and lists side by side.

---

## 3. Home Screen & Monthly Budget

- **Month Switcher**: Tap `<` or `>` at the top of the summary card to browse previous or upcoming months.
- **Animated Totals**: View your total spend for the selected month alongside **Today's** spend badge.
- **Monthly Budget Ring**: Shows how much of your monthly limit you have spent:
  - **Violet-to-Magenta**: Within budget (`< 80%`).
  - **Amber Soft Warning**: At `80% – 99%` of your budget, a gentle reminder banner appears with your remaining balance.
  - **Rose Alert**: At `100%+`, shows how much you have exceeded your monthly limit.
- **Activity Feed & Pagination**:
  - Transactions are grouped under **Today**, **Yesterday**, and specific dates with daily subtotals.
  - Large months load smoothly **20 transactions at a time** as you scroll, with a **Showing X of Y** indicator and a **Load more** button at the bottom.
  - **Swipe Left** on any transaction card to delete it immediately (tap **UNDO** in the snackbar to restore it).
  - **Tap** any transaction card to open its full detail view, where you can **Edit** or **Delete** it.

---

## 4. Adding & Editing Expenses

Tap the central **+** button from any screen to open the expense sheet:
1. **Enter Amount**: Use the custom numeric keypad with haptic tap feedback. Commas format automatically in Indian style (`1,23,456`).
2. **Pick Category**: Scroll horizontally and tap a category pill, or tap **+ Custom** to create a brand-new category with your own icon and gradient color.
3. **Choose Payment Mode**: Select **UPI**, **Card**, or **Cash**.
4. **Set Date & Time**: Defaults to **Now**. Tap **Yesterday** or the date pill to pick any custom date and time.
5. **Add a Note** *(optional)*: E.g., `"Blue Tokai Coffee"` or `"Metro Card"`.
6. **Save**: Tap **Save Expense** (or **Update Expense** when editing). On tablets/landscape, the form and keypad sit side by side for faster entry.

---

## 5. Analytics (Stats Tab)

- **Period Toggle**: Switch between **Weekly** (last 7 days), **Monthly**, and **Yearly** views.
- **Spending Trend Bar Chart**: Shows daily (or monthly in Yearly mode) spend bars with a dashed average line. **Tap any bar** to inspect the exact date and amount.
- **Category Split Donut Chart**: **Tap any slice** on the donut chart (or any row in the breakdown list below) to highlight that category and view its exact rupee total and percentage share.

---

## 6. Search & Multi-Filter

Find any past transaction quickly:
- **Keyword Search**: Type merchant names, notes, categories, payment modes, or amounts.
- **Payment Mode Chips**: Filter by **All Modes**, **UPI**, **Card**, or **Cash**.
- **Date Range**: Filter by **All Time**, **This Week**, **This Month**, **Last 30 Days**, or **Custom** (opens a calendar range picker).
- **Category Filter**: Tap one or multiple category pills to narrow results.
- Results show a live count + total spend bar and automatically paginate as you scroll.

---

## 7. Settings, Backups & App Lock

### Monthly Budget & Categories
- **Monthly Budget**: Tap to enter a custom limit or pick presets (`₹15K`, `₹25K`, `₹40K`, `₹60K`). Enter `0` to disable budget tracking.
- **Manage Categories**: Add custom categories or delete custom categories you no longer need (existing expenses under a deleted custom category safely move to **Other**).

### Theme, Security & Forgot PIN
- **Theme**: Follows **System** theme by default, and lets you switch anytime between **Dark**, **Light**, or **System**.
- **App Lock (Biometric / PIN)**: Toggle ON to set a 4-digit PIN and an optional security recovery question. When enabled, you can also tap **Change / Reset PIN** in Settings anytime.
- **Forgot PIN?**: Tap **Forgot PIN?** on the lock screen to set a new PIN via Biometric verification or your recovery answer, or choose **Reset PIN & Unlock App** to safely clear the forgotten lock without losing any expense data.

### Time-to-Time Reminders & Budget Alerts
- **Reminders & Alerts**: Toggle ON **Time-to-Time Reminders** in Settings and pick your preferred schedule (**Every 6h**, **Twice daily**, or **Daily**).
- **Budget Alerts**: Automatically sends a high-priority local notification when your monthly spend reaches **80%** or **100%+**.
- **Send Test Alert Now**: Preview a live reminder notification directly from Settings.

### Offline Backup & Restore
Mera Karcha stores backups 100% locally with zero network access:
- **Export Backup (JSON)**: Opens the backup sheet — tap **Save Offline Backup Now** to save immediately to `Downloads/MeraKarcha/` and the app's built-in backup vault, or tap **Choose Folder (Files App)** to pick any custom folder/SD card.
- **Restore Backup (JSON)**: Pick any saved backup from your device vault (with 1-tap Restore, Share, or Delete) or tap **Browse Device Files** to open an external `.json` file.
- **Export Spreadsheet (CSV)**: Saves transactions in `.csv` format for Excel or Google Sheets.
- **Import CSV**: Imports rows formatted as `id,date_time,amount_inr,category,payment_mode,note` from local backups or external files.

---

## 8. Quick Troubleshooting

- **Biometric prompt doesn't appear**: Ensure at least one fingerprint or face credential is enrolled in your Android device's Security settings. You can always unlock using your 4-digit PIN.
- **Need to move data to a new phone?**: Use **Export Backup (JSON)** on your old device, copy the `.json` file over USB/Quick Share, and use **Restore Backup (JSON)** on your new device.
