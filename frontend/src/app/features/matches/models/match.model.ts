import { Player } from './player.model';

export type MatchStage =
  | 'GROUP_STAGE'
  | 'ROUND_OF_32'
  | 'ROUND_OF_16'
  | 'QUARTER_FINAL'
  | 'SEMI_FINAL'
  | 'THIRD_PLACE'
  | 'FINAL';

export type MatchStatus =
  | 'SCHEDULED'
  | 'ONGOING'
  | 'COMPLETED'
  | 'POSTPONED'
  | 'CANCELLED';

export interface TeamSummary {
  id: string;
  name: string;
  countryCode: string;
}

export interface MatchScore {
  home: number;
  away: number;
}

export interface MatchLocation {
  cityId: string;
  cityName: string;
  stadiumName: string;
}

export interface Match {
  id: string;
  matchCode: string;
  kickoffAt: string;
  stage: MatchStage;
  group: string | null;
  status: MatchStatus;
  score: MatchScore | null;
  homeTeam: TeamSummary | null;
  awayTeam: TeamSummary | null;
  location: MatchLocation;
  /** True for an invented sample fixture; always labelled as such. */
  demo?: boolean;
}

export type GoalType = 'NORMAL' | 'PENALTY' | 'OWN_GOAL' | 'FREE_KICK';

export interface Goal {
  scorerId: string;
  scoringTeamId: string;
  assistId: string | null;
  minute: number;
  addedTime: number | null;
  type: GoalType;
}

export interface MatchLineup {
  teamId: string;
  playerIds: string[];
  captainId: string;
}

export interface MatchDetails {
  match: Match;
  goals: Goal[];
  lineups: MatchLineup[];
  homeTeamDetails?: TeamMatchDetail | null;
  awayTeamDetails?: TeamMatchDetail | null;
}

export interface TeamMatchDetail {
  id: string;
  name: string;
  countryCode: string;
  flagUrl: string | null;
  coach: string | null;
  squad: Player[];
  history: {
    matchesPlayed: number; wins: number; draws: number; losses: number;
    goalsScored: number; goalsConceded: number; cleanSheets: number; winPercentage: number | null;
  };
  lineupStatus: string;
}

