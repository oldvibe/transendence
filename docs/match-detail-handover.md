# Match detail extension — work in progress

`GET /api/v1/matches/{matchId}` remains public and retains `match`, `goals`,
and `lineups`. Two additive fields, `homeTeamDetails` and `awayTeamDetails`,
are null when the corresponding team reference is unknown.

```ts
interface TeamMatchDetail {
  id: string; name: string; countryCode: string;
  flagUrl: string | null; coach: string | null;
  squad: Player[]; history: TeamHistory; lineupStatus: 'UNAVAILABLE';
}
interface Player {
  id: string; name: string; jerseyNumber: number;
  position: 'FORWARD' | 'MIDFIELDER' | 'DEFENDER' | 'GOALKEEPER';
  teamId: string;
  stats: { goals: number; assists: number; yellowCards: number; redCards: number; starts: number; minutesPlayed: number };
}
interface TeamHistory {
  matchesPlayed: number; wins: number; draws: number; losses: number;
  goalsScored: number; goalsConceded: number; cleanSheets: number;
  winPercentage: number | null;
}
```

History is computed from matches in this database with `COMPLETED` status and
both scores present, strictly before both the requested match kickoff and the
current instant. This is not a complete historical record. Zero means no
qualifying stored matches; `winPercentage` is null when the denominator is
zero. Scores are compared as stored; penalty-shootout scores are not modelled,
so a tied score is a draw. Squad entries are current stored team players, not
a verified or historical World Cup roster. An empty array means none stored.
`flagUrl` is currently null; placeholder manager `TBA` becomes null.

Legacy lineup IDs remain unchanged. Formation, starters, substitutes, captain
availability, tactical coordinates and confirmed/predicted state have not yet
been modelled in the database. Do not treat the new `UNAVAILABLE` status as a
representation of a confirmed or predicted lineup. The match detail page displays the data currently provided by the API and labels
these limitations. A confirmed or predicted lineup needs additional modelling
and a separately agreed contract.

Errors follow the standard API contract: malformed UUID 400, unknown match 404,
unexpected server error 500. Language selection uses `lang` or
`Accept-Language`; existing catalog fallback rules apply.
