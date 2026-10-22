# Other Services assessment form — conditional rendering

Source: `app/src/main/java/org/medtroniclabs/uhis/ui/assessment/fragment/AssessmentOtherServicesFragment.kt`

The Other Services form is rendered by `FormGenerator` from a server-supplied layout.

**This screen has no conditional rendering.** What the layout returns for
`MenuConstants.OTHER_SERVICES` is exactly what renders, for every user and every member.
Nothing is shown, hidden, prefilled, made read-only or re-rendered after
`formGenerator.populateViews(data.formLayout)` runs.

---

## Why there is nothing to document

Each mechanism that drives conditional rendering on the other assessment forms is either
absent or a no-op here:

| Mechanism | State on this screen |
| --- | --- |
| Value-change lambda | **Not present** — `FormGenerator` is constructed without the trailing lambda argument, so no field change triggers a re-render |
| `onRenderingComplete()` | empty — no section toggles by tag, no prefill |
| `loadLocalCache(...)` | empty — no SK/SS cascade, no spinner injection; there are no `shasthyaKormiListResponse` / `shasthyaShebikaListResponse` observers on this fragment |
| `onCheckBoxDialogueClicked(...)` | empty — no dialog-driven visibility |
| `onUpdateInstruction(...)` | empty |
| `onInstructionClicked(...)` | empty |
| `onPopulate`, `onInformationHandling`, `onAgeCheckForPregnancy`, `handleMandatoryCondition`, `onAgeUpdateListener`, `onQRScanRequested` | all empty |

The only observer attached is `formLayoutsLiveData`, which renders the layout once on
`SUCCESS` and otherwise only toggles the progress indicator.
