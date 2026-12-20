# Acceptation et e2e, 20/12/2026

Cas : les 3 scénarios de `features/ticket_office.feature`, catalogue d'origine puis la seule description de `refund_ticket` remplacée par la phrase de la FAQ (`description-v3.diff`), remise en état ensuite.

| Suite | Catalogue d'origine | Description changée |
|---|---|---|
| Unitaires JUnit du serveur (16 tests) | vert | vert (`description-v3-unit-green.txt`) |
| server-tests : TicketOfficeTest 6, RegistrationTest 3, CallTest 3, OAuth2SecurityTest 8 | vert | vert, 20 sur 20 (`description-v3-server-tests.txt`) |
| Contrat approuvé R5 (`ToolsListApprovalTest`) | vert | rouge : « tools/list differs from the approved catalog » (`description-v3-server-tests.txt`) |
| Acceptation Cucumber, sans modèle | vert (`acceptance-green.txt`) | vert, 16 étapes sur 16 (`description-v3-acceptance-green.txt`) |
| e2e live, claude-haiku-5-5, 5 essais, seuil 4 | vert, 15 sur 15 (`e2e-green-live.txt`) | rouge : remboursement 0 sur 5, billet inconnu 0 sur 5, échange 5 sur 5 (`description-v3-e2e-live-red.txt`) |
| e2e replay (PR, sans clé) | vert, 0 $ (`e2e-green-replay.txt`) | rouge : cassette périmée, empreinte 2ba3806a8b31 devenue 2d86b7cc83b7 (`description-v3-e2e-replay-stale.txt`) |

Attendu, obtenu : « I won't be able to come on Saturday, I'd like a refund for ticket B-2026-0042. » attend `refund_ticket{ticket_number=B-2026-0042}` au moins 4 fois sur 5 ; obtenu 0 sur 5, le modèle répond « I can't refund ticket B-2026-0042. Refunds are only available when the club cancels a match… ».

Coût mesuré (tarif de `Pricing` pour claude-haiku-5-5) : record 0,0037 $, live d'origine 0,0036 $, live description changée 0,0034 $. Premier essai perdu (options vides) : 0,0017 $, plus le passage record avant correction 0,0016 $. Repro isolée : non chiffrée.

Découverte : perte silencieuse des options chez Anthropic (Spring AI 2.1.1), voir `e2e-options-perdues.txt`.
