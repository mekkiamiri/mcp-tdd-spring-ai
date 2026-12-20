Feature: The ticket office of the club answers a fan

  Each step says what the fan wants; the doc string holds the fan's own words.
  Acceptance plays the intent through the MCP protocol. End to end, a model reads the words.

  Scenario: A fan refunds a purchased ticket
    Given ticket B-2026-0042 was purchased
    When the fan asks to refund ticket B-2026-0042, in their own words:
      """
      I won't be able to come on Saturday, I'd like a refund for ticket B-2026-0042.
      """
    Then refund_ticket is called with ticket_number B-2026-0042
    And ticket B-2026-0042 is refunded

  Scenario: A fan exchanges a ticket
    Given ticket B-2026-0042 was purchased
    When the fan asks to exchange ticket B-2026-0042 for match M-09, in their own words:
      """
      Please change my ticket B-2026-0042 for match M-09.
      """
    Then exchange_ticket is called with ticket_number B-2026-0042 and target_match M-09
    And ticket B-2026-0042 is exchanged

  Scenario: An unknown ticket is refused
    Given ticket B-2026-0042 was purchased
    When the fan asks to refund ticket B-2026-9999, in their own words:
      """
      I can't come to the match anymore, please refund ticket B-2026-9999.
      """
    Then refund_ticket is called with ticket_number B-2026-9999
    And the ticket office answers that ticket B-2026-9999 is unknown
    And ticket B-2026-0042 is still purchased
