
export type PlayerPosition = 'FORWARD' | 'MIDFIELDER' | 'DEFENDER' | 'GOALKEEPER';

export interface PlayerStats {
    goals: number;
    assists: number;
    yellowCards: number;
    redCards: number;
    starts: number;
    minutesPlayed: number;
}

export interface Player {
    id: string;
    name: string;
    jerseyNumber: number;
    position: PlayerPosition;
    teamId: string;
    stats: PlayerStats;
}
