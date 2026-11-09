
// Note: home and away are used as conventions for two sides of a match,
// it does imply the actual home and away teams in a tournament.
// The first team is considered the home team and the second team is considered the away team.

export enum MatchStatus {
    Scheduled = 'Scheduled',
    Ongoing = 'Ongoing',
    Completed = 'Completed',
    Postponed = 'Postponed',
    Cancelled = 'Cancelled'
}

export enum GoalType {
    Normal = 'Normal',
    Penalty = 'Penalty',
    OwnGoal = 'Own Goal',
    FreeKick = 'Free Kick'
}

export enum Round {
    GroupStage = 'Group Stage',
    RoundOf32 = 'Round of 32',
    RoundOf16 = 'Round of 16',
    QuarterFinals = 'Quarter Finals',
    SemiFinals = 'Semi Finals',
    ThirdPlacePlayoff = 'Third Place Playoff',
    Final = 'Final'
}

export interface MatchScore {
    home: number;
    away: number;
}

export interface MatchLocation {
    stadiumId: number;
    cityId: number;
}

export interface Match {
    id: number;
    homeTeamId: number;
    awayTeamId: number;
    date: string;
    location: MatchLocation;
    status: MatchStatus;
    score: MatchScore | null;
    round: Round;
    group?: string;
}

export interface Goal {
    scorerId: number;
    scoringTeamId: number;
    assistId: number | null;
    minute: number;
    addedTime?: number;
    type: GoalType;
}

export interface MatchLineup {
    teamId: number;
    playerIds: number[];
    captainId: number;
}

export interface MatchDetails {
    match: Match;
    goals: Goal[];
    lineups: MatchLineup[];
}
