import { Component, input} from '@angular/core';
import { User } from '@/core/auth/auth.models';

@Component({
  selector: 'app-profile-dropdown',
  templateUrl: './profile-dropdown.html',
  styleUrls: ['./profile-dropdown.scss']
})

export class ProfileDropdownComponent {

  readonly user = input.required<User>();

}
