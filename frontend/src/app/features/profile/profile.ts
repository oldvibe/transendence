import { Component, inject, computed } from '@angular/core';
import { AuthService } from '@/core/auth/auth.service';
import { User } from '@/core/auth/auth.models';
import { FormControl, FormGroup, Validators } from '@angular/forms';

@Component({
  selector: 'app-profile',
  templateUrl: './profile.html',
  styleUrl: './profile.scss'
})
export class Profile {
  private readonly auth = inject(AuthService);

  welcomeMessage() {
   return 'Welcome, ' + (this.auth.currentUser() ? this.auth.currentUser()?.displayName : 'Guest');
  }
}

