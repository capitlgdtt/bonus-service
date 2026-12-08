# Матрица требований варианта 4

| № | Требование | Реализация | Проверка |
| --- | --- | --- | --- |
| 1 | Начисление 5% от денежной части | Rules.accrual, Ledger ACCRUAL | U1, U3, A2 |
| 2 | Округление начисления вниз | Rules.accrual, FLOOR | U2 |
| 3 | Максимум 30% стоимости | Rules.withinLimit | U4, A4 |
| 4 | Списание в пределах баланса | Ledger REDEMPTION | A5 |
| 5 | Только положительное списание | Ledger.apply | A5 |
| 6 | Исключение оплаченной бонусами части | Rules.accrual | U3 |
| 7 | Уменьшение баланса при списании | Ledger REDEMPTION | S1 |
| 8 | Увеличение баланса при начислении | Ledger ACCRUAL | A2, S1 |
| 9 | Отмена начисления при возврате | Ledger REFUND | S2, S5 |
| 10 | Повторное начисление по операции исключено | Ledger.journal | A3, S4 |
| 11 | Повторное списание по операции исключено | Ledger.journal | S1 |
| 12 | Уникальный operationId | Ledger.journal и OperationConflict | A3 |
| 13 | Повтор не меняет баланс | Ledger.apply, возврат записи журнала | A3, S1, S4 |
| 14 | Доступен текущий баланс | BonusHttp, Ledger.balance | A1, A2, S1 |

