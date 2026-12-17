# Advanced Dashboard Plan - Beat the Competition

## Current State Analysis
- **Our PR #92**: Safe-to-Spend ring, balance, income/expense cards, weekly chart, insight chips
- **Competitor PR #84**: Pocket ledger theme, blueprint/dark mode, ledger-style transactions, quick entry preview, navigation to other screens, last 7 days chart

## Advanced Features to Implement

### 1. 📅 Smart Calendar with Bills & Recharges
- Calendar view showing daily expenses + upcoming bills
- Recurring bill/recharge detection from transaction patterns
- Visual markers: dots for expenses, bill icons for upcoming payments
- Tap day → see bills due, expenses, income
- Sync with Google Calendar (optional, later)

### 2. 💡 AI/ML Expense Intelligence
- **Useful vs Non-Useful Categorization**:
  - Useful: Food, Transport, Healthcare, Education, Utilities, Savings
  - Non-Useful: Entertainment, Shopping, Dining Out, Subscriptions, Impulse buys
- On-device ML using simple rule-based + keyword matching (no external deps)
- Confidence scoring for each categorization
- User can override/teach the model

### 3. 📊 Savings Projection Calculator
- "If you reduce non-useful spend by X%, you save ₹Y/month"
- Interactive slider (5%, 10%, 15%, 20%, 25%)
- Shows projected annual savings
- Visual: animated counter + chart
- "What-if" scenarios

### 4. 🔄 Recurring Bills & Subscription Tracker
- Auto-detect recurring from transaction patterns (same amount, same merchant, monthly)
- Manual add/edit for bills: Rent, Electricity, Internet, Phone, Subscriptions
- Upcoming bills list with due dates
- Calendar integration
- "Sufficient balance" check before due dates

### 5. 🎯 Advanced Insights & Predictions
- Spending velocity (daily burn rate)
- "Days until broke" at current rate
- Category trend analysis (up/down vs last month)
- Anomaly detection (unusual large transactions)
- Smart budget recommendations

### 6. 🎨 Professional UI/UX Polish
- Micro-animations: spring, stagger, shared element transitions
- Reduced motion support
- Haptic feedback on key actions
- Skeleton loaders for async data
- Empty states with illustrations
- Tablet/landscape adaptive layouts

### 7. 💰 Financial Health Score
- Composite score (0-100) based on:
  - Savings rate
  - Budget adherence
  - Bill payment history
  - Emergency fund adequacy
  - Debt-to-income ratio
- Visual gauge with breakdown

---

## Implementation Order

### Phase 1: Core Data Models & Detection (Week 1)
1. `RecurringBill` entity + repository
2. `ExpenseCategory` enum (Useful/NonUseful/Neutral)
3. Pattern detection for recurring transactions
4. ML categorization service (rule-based + keywords)

### Phase 2: Calendar & Bills UI (Week 1-2)
1. Calendar composable with bill markers
2. Upcoming bills list component
3. Bill detail/edit sheet
4. Calendar screen integration

### Phase 3: Savings Calculator & Projections (Week 2)
1. Savings projection component
2. Interactive slider
3. What-if scenarios
4. Integration with insights

### Phase 4: Advanced Insights & Health Score (Week 2-3)
1. Financial health score algorithm
2. Spending velocity calculator
3. Anomaly detection
4. Predictive insights

### Phase 5: Dashboard Integration & Polish (Week 3)
1. Enhanced SafeToSpendCard with health score
2. New insight chips (savings potential, health score)
3. Animations & transitions
4. Tablet layout

### Phase 6: Testing & Demo Prep (Week 3-4)
1. Unit tests for all new logic
2. UI tests
3. Demo script & screenshots
4. Video recording

---

## Screenshot/Video Checklist for Demo

### Must Show:
1. **Home Dashboard** - Safe-to-Spend ring, health score, savings projection teaser
2. **Calendar View** - Monthly view with bill dots, tap day → bills + expenses
3. **Upcoming Bills** - List with due dates, sufficient balance indicator
4. **Savings Calculator** - Slider interaction, animated counter
5. **AI Categorization** - Transaction list with useful/non-useful badges
6. **Insights Panel** - Spending velocity, days until broke, anomalies
6. **Animations** - Spring transitions, stagger, shared elements
7. **Light/Dark Themes** - Both modes working
8. **Quick Entry** - Still works with new features

### Video Script (60-90 sec):
1. Open app → Home dashboard (show animations)
2. Swipe to Calendar → tap day with bills
3. Show Upcoming Bills list → sufficient balance check
4. Savings Calculator → drag slider → see projection
5. Transaction list → AI badges (useful/non-useful)
6. Insights → health score, velocity, anomalies
7. Theme toggle → light/dark
8. Quick entry → add transaction → see instant update

---

## Files to Create/Modify

### New Files:
- `domain/model/RecurringBill.kt`
- `domain/model/ExpenseCategory.kt`
- `domain/model/FinancialHealth.kt`
- `domain/model/SavingsProjection.kt`
- `data/local/entity/RecurringBillEntity.kt`
- `data/repository/RecurringBillRepository.kt`
- `domain/usecase/GetRecurringBillsUseCase.kt`
- `domain/usecase/DetectRecurringBillsUseCase.kt`
- `domain/usecase/CategorizeExpenseUseCase.kt`
- `domain/usecase/CalculateSavingsProjectionUseCase.kt`
- `domain/usecase/CalculateFinancialHealthUseCase.kt`
- `ui/components/CalendarView.kt`
- `ui/components/UpcomingBillsList.kt`
- `ui/components/SavingsProjectionCard.kt`
- `ui/components/FinancialHealthGauge.kt`
- `ui/components/ExpenseCategoryBadge.kt`
- `ui/components/BillDetailSheet.kt`
- `ui/screens/calendar/CalendarScreen.kt`
- `ui/screens/calendar/CalendarViewModel.kt`
- `ui/screens/bills/BillsScreen.kt`
- `ui/screens/bills/BillsViewModel.kt`
- `ui/theme/ExpenseCategoryColors.kt`

### Modified Files:
- `HomeViewModel.kt` - Add health score, savings projection, bill data
- `HomeScreen.kt` - Integrate new components
- `DashboardComponents.kt` - Add FinancialHealthGauge, SavingsProjectionCard
- `TransactionItem.kt` - Add category badge
- `NavGraph.kt` - Add Calendar, Bills routes
- `BottomNavBar.kt` - Add Calendar tab

---

## Competitive Advantages

| Feature | Competitor (PR #84) | Our Advanced Dashboard |
|---------|---------------------|------------------------|
| Theme | Paper/Blueprint | Professional gradient + glassmorphism |
| Calendar | None | **Smart calendar with bills** |
| Bills Tracking | None | **Auto-detect + manual + calendar sync** |
| AI Categorization | None | **Useful/Non-Useful with ML** |
| Savings Projection | None | **Interactive what-if calculator** |
| Financial Health | None | **Composite score 0-100** |
| Predictive Insights | None | **Velocity, anomalies, days-to-broke** |
| Animations | Basic | **Spring, stagger, shared element** |
| Tablet Support | Basic | **Adaptive two-pane layouts** |

---

## Quick Wins for Immediate Impact

1. **Add FinancialHealthGauge** to SafeToSpendCard (top right)
2. **Add SavingsProjectionCard** below weekly chart
3. **Add ExpenseCategoryBadge** to TransactionItem
4. **Create Calendar screen** with bill markers (new bottom nav tab)
5. **Add UpcomingBillsList** as horizontal scroll on Home
6. **Implement rule-based categorization** (no ML deps needed)

---

## Timeline
- **Today**: Phase 1-2 core models + Calendar + Bills detection
- **Tomorrow**: Phase 3-4 Savings + Health + Insights
- **Day 3**: Phase 5 Integration + Polish + Animations
- **Day 4**: Phase 6 Testing + Demo + Screenshots + Video