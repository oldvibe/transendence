

import { Player } from './player.model';

export interface Squad {
    teamId: string;
    players: Player[];
    manager: string;
}

export interface Team {
    id: string;
    name: string;
    officialName: string;
    nickname: string | null;
    countryCode: string;
}
