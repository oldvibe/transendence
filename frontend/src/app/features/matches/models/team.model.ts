

import { Player } from './player.model';

export interface Squad {
    players: Player[];
    manager: string;

    // Ordered: first is captain, second is vice-captain, etc.
    captainPlayerIds: number[];
}

export interface Team {
    id: number;
    nationOfficialName: string;
    nationCommonName: string;
    nickname: string;
    flagUrl: string | null;
    squad: Squad;
}