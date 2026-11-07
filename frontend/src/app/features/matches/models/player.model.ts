export enum Position {
    Forward = 'Forward',
    Midfielder = 'Midfielder',
    Defender = 'Defender',
    Goalkeeper = 'Goalkeeper'
}

export interface PlayerStats {
    goals: number;
    assists: number;
    yellowCards: number;
    redCards: number;
    starts: number;
    minutesPlayed: number;
}

export interface Player {
    id: number;
    name: string;
    jerseyNumber: number;
    position: Position;
    teamId: number;
    stats: PlayerStats;
}

