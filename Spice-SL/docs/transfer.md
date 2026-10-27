# Transfer

Community health workers open Transfer from the landing drawer (`LandingActivity`, menu id `transfer`). That starts `TransferActivity`, a Compose host with no single analytics journey (`getUserJourney()` returns null). The drawer tap is not gated on the network. The network check runs only when a landing card is tapped: Member Transfer or Household Transfer. Later screens keep working from local data.

Nothing in either flow writes a transfer. Confirm builds a success screen and stops there. No Room update and no API call.

## Layout

```
ui/transfer/
  TransferActivity.kt
  navigation/     routes, NavHost, graph, navigate helpers
  screens/        one composable per step, plus shared cards
  viewmodel/      one Hilt ViewModel per step that owns data
  model/          member catalog, filters, destination village, success payload
```

Screens do not take a `NavController`. The graph passes `onBack`, `onConfirm`, and the other navigation callbacks. `TransferNavigation.kt` is the only place that calls `navigate`.

Every transfer ViewModel extends `BaseViewModel` and takes `@param:IoDispatcher dispatcherIO`. Coroutine work runs on that dispatcher. Room `LiveData` is still observed with `flowOn(Dispatchers.Main.immediate)`, because `LiveData.observeForever` must run on the main thread. Screen state is `StateFlow`, collected with `collectAsStateWithLifecycle`. The two household lists that come from Room stay `LiveData` (`observeAsState`).

A screen that needs data from an earlier step reads that step's ViewModel while the earlier destination is still on the back stack (`backStackViewModel` in `TransferNavGraph`). Household ids that must survive on their own are route arguments.

## Member transfer

Five steps. The progress bar is shown on search (step 1), results (step 2), and Select Destination (step 4). Member details and destination household details do not show it.

| Step | Route | Screen | ViewModel | Data |
| --- | --- | --- | --- | --- |
| 1 | `MemberSearchFilters` | `TransferSearchFiltersScreen(MEMBER)` | `TransferSearchFiltersViewModel` | Hard-coded division → village list. Gender and age are optional. Search filters `TransferMemberCatalog`. |
| 2 | `MemberResults` | `MemberResultsScreen` | `MemberResultsViewModel`, plus the filters ViewModel still on the stack | The catalog list copied from step 1. The text field filters name, mobile, and NID on this screen only. |
| 3 | `MemberTransferMemberDetails` | `MemberTransferMemberDetailsScreen` | `MemberTransferMemberDetailsViewModel` | The member chosen on step 2. The graph stores it with `show` so later screens can still read it. |
| 4 | `DestinationHouseholdList` | `DestinationHouseholdListScreen` | `HouseholdListViewModel` (existing household search ViewModel, not a transfer class) | Logged-in user's Shasthya Shebikas, then that SS's sub-villages, then households in the chosen sub-village. Room. |
| 5 | `MemberTransferHouseholdDetails` | `MemberTransferHouseHoldDetailsScreen` | `MemberTransferHouseholdDetailsViewModel` | One household card (`getHouseholdCardDetailLiveData`) and its active members (`getAllHouseHoldMembersLiveData`). The member name comes from `MemberTransferMemberDetailsViewModel`. |
| Done | `MemberTransferSuccess` | `MemberTransferSuccessScreen` | none | Reads the member and the household from the two previous ViewModels. Done pops back to the landing screen. |

Search stays disabled until a village is chosen. Gender defaults to Any and age defaults to Any. The catalog matches the sample villages in `GeoFilterState` (Char Goaljan, Bashbari, and the other names in that map). A member has no stable id, so the object itself is what later screens hold.

If the chosen member is the household head and `totalInHousehold > 1`, Transfer opens a bottom sheet and asks for a new head. Continue shows a toast and then opens Select Destination. The new head is not saved.

The destination household details screen loads itself from `householdId` on the route. A missing card calls `onBack`. The button label is Confirm Transfer, and the card says the member will be added. Confirm does not save.

When the member is the only person in the source household (`totalInHousehold <= 1`), the success card adds a note that the source household will be archived. That note is display only.

## Household transfer

Four steps. The progress bar is shown on search (step 1), results (step 2), and destination village (step 4). Household details do not show it.

| Step | Route | Screen | ViewModel | Data |
| --- | --- | --- | --- | --- |
| 1 | `HouseholdSearchFilters` | `TransferSearchFiltersScreen(HOUSEHOLD)` | Its own `TransferSearchFiltersViewModel` | Same location dropdowns as member search. No gender, age, or catalog search. Search only checks that a village is selected. |
| 2 | `HouseholdResults` | `HouseholdResultsScreen` | `HouseholdResultsViewModel` | Device households from `getFilteredHouseholdsLiveData`. The location chosen on step 1 is not applied to this query. |
| 3 | `HouseholdTransferHouseholdDetails` | `HouseholdTransferDetailsScreen` | `HouseholdTransferHouseholdDetailsViewModel` | Card from `getHouseholdCardDetailLiveData`. Active members from `getAllHouseHoldMemberList`, household head first. One-shot member read. |
| 4 | `HouseholdDestinationVillage` | `HouseholdDestinationVillageScreen` | `HouseholdDestinationVillageViewModel` | The same household card, plus sub-villages of the logged-in user's Shasthya Shebikas. |
| Done | `HouseholdTransferSuccessRoute` | `HouseholdTransferSuccessScreen` | none | The outcome is on the route. Opening this screen removes the search flow back through `HouseholdSearchFilters`. Done finishes `TransferActivity`. |

The results search box filters the Room list. Blank text clears the filter immediately. A single character is ignored. Two or more characters are applied after 500 ms. The row that was opened stays highlighted when the user comes back (`selectedHouseholdId`).

The details screen loads itself from `householdId`. A missing card calls `onBack`. The button label is Transfer and there is no "will be added" banner. Transfer opens the destination village for that same id.

A destination village card shows the sub-village, parent village, Shasthya Shebika, and how many households are already there. It does not show an SK line. Continue stays disabled until a village is selected, then a confirm sheet opens. Confirm builds `HouseholdTransferOutcome` and does not save it.

The new household number is `"HH-"` plus `(householdCount + 1)` padded to 4 digits. The success card shows the family name, that new number, the destination sub-village, how many members moved, and the source number marked vacant. There is no Assigned SK cell.

## Shared rules

- `TransferSearchFiltersViewModel` is one class and two instances. Member search and household search each get their own back-stack entry, so gender, age, and catalog results stay on the member instance.
- `GeoFilterState` holds division, district, upazila, union, and village. Choosing a level clears every level below it. The lists are the private `GEO` map in that file, not the device's villages.
- `HouseholdTransferDetailsScreen` and `MemberTransferHouseHoldDetailsScreen` share the card layout in `HouseholdDetailsBody.kt`. Each one takes its own ViewModel and calls `load(householdId)` inside the composable.
- `HouseholdDestinationVillageScreen` also calls `load(householdId)` itself.
- A failed load pops the screen. The graph does not start these loads.
- Bottom sheets (head reassignment, household confirm) keep their open/closed state in the composable with `remember`, not in a ViewModel.

## What is still sample or unused

- Member identity, services, gender, age, and the location dropdowns are sample data. Household lists, household cards, members on the details screens, SS, and destination sub-villages are Room.
- The household results list is every stored household that matches the text search. It is not limited to the village chosen on the filter screen.
- The details card shows the household header and the member list. It does not show an Assigned SK row.
- `MemberTransferHouseholdDetailsViewModel.readLoggedInSkName()` is not called. Member success shows the destination household's Shasthya Shebika name in the SK/SS cell.
- Head reassignment, the new household number, and both success screens are not written back to the database.
- Transfer screens are not listed in `docs/ANALYTICS_SCREEN_MAP.md`.
