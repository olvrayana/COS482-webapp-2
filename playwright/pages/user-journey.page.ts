import { APIRequestContext, expect, Page } from '@playwright/test';

export interface SignUpData {
  username: string;
  email: string;
  password: string;
  repeatPassword?: string;
}

export interface ProfileUpdatePayload {
  userFirstName?: string;
  userLastName?: string;
  userMail?: string;
  userAddress?: string;
  city?: string;
  country?: string;
  phoneNumber?: string;
  interests?: string;
}

/**
 * Page Object para os fluxos de cadastro, autenticação e perfil ligados ao UserService.
 * Usa apenas locators e asserções com auto-wait explícito (sem sleeps fixos).
 */
export class UserJourneyPage {
  constructor(private readonly page: Page) {}

  async ensureLoggedOut(): Promise<void> {
    await this.page.goto('/');
    const logIn = this.page.getByText('Log In');
    const logOut = this.page.getByText('Log Out');
    await expect(logIn.or(logOut)).toBeVisible();

    if (await logOut.isVisible()) {
      await logOut.click();
    }
    await expect(logIn).toBeVisible();
  }

  async goToSignUp(): Promise<void> {
    await this.page.goto('/signup');
    await expect(this.page.getByRole('heading', { name: 'Sign Up Now' })).toBeVisible();
  }

  async submitSignUp(data: SignUpData): Promise<void> {
    await this.page.locator('input[name="username"]').fill(data.username);
    await this.page.locator('input[name="userMail"]').fill(data.email);
    await this.page.locator('input[name="password"]').fill(data.password);
    await this.page.locator('input[name="repeatPassword"]').fill(data.repeatPassword ?? data.password);
    await this.page.locator('button[type="submit"]').click();
  }

  async login(username: string, password: string): Promise<void> {
    await this.page.goto('/login');
    await expect(this.page.getByRole('heading', { name: 'Login Now' })).toBeVisible();
    await this.page.locator('input[name="username"]').fill(username);
    await this.page.locator('input[name="password"]').fill(password);
    await this.page.locator('button[type="submit"]').click();
    await expect(this.page.getByRole('heading', { level: 1, name: 'The best way to learn' })).toBeVisible();
  }

  async openOwnProfile(expectedUsername: string): Promise<void> {
    await this.page.getByRole('link', { name: 'My Profile', exact: true }).click();
    await expect(this.page).toHaveURL(new RegExp(`/profile/${expectedUsername.toLowerCase()}$`));
    await expect(this.page.locator('#name')).toHaveText(expectedUsername);
  }

  /**
   * Atualiza o perfil do usuário autenticado via PUT /api/users/{internalName},
   * exercitando UserService.updateUser com a sessão ativa do navegador.
   */
  async updateProfileViaApi(internalName: string, changes: ProfileUpdatePayload): Promise<number> {
    return this.page.evaluate(
      async ({ targetInternalName, payload }) => {
        const meResponse = await fetch('/api/users/myProfile', { credentials: 'same-origin' });
        if (!meResponse.ok) {
          return meResponse.status;
        }
        const me = await meResponse.json();
        const updateResponse = await fetch(`/api/users/${targetInternalName}`, {
          method: 'PUT',
          credentials: 'same-origin',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ userID: me.userID, ...payload }),
        });
        return updateResponse.status;
      },
      { targetInternalName: internalName, payload: changes }
    );
  }

  async logout(): Promise<void> {
    const logOut = this.page.getByText('Log Out');
    if (await logOut.isVisible()) {
      await logOut.click();
    }
    await expect(this.page.getByText('Log In')).toBeVisible();
  }

  static basicAuthHeader(username: string, password: string): string {
    return `Basic ${Buffer.from(`${username}:${password}`).toString('base64')}`;
  }

  static async deleteUserAsAdmin(request: APIRequestContext, internalName: string): Promise<number> {
    const response = await request.delete(`/api/users/${internalName}`, {
      headers: {
        Authorization: UserJourneyPage.basicAuthHeader('admin', 'pass'),
      },
    });
    return response.status();
  }
}
