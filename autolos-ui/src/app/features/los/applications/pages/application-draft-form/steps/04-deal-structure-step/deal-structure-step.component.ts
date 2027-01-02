import { Component, input, output, signal } from '@angular/core';
import { FormArray, FormGroup, ReactiveFormsModule } from '@angular/forms';

@Component({
  selector: 'app-deal-structure-step',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './deal-structure-step.component.html',
  styleUrl: './deal-structure-step.component.scss',
})
export class DealStructureStepComponent {
  /** Parent's form.controls.dealStructure FormArray */
  readonly dealStructureArray = input.required<FormArray<FormGroup>>();
  /** Emitted when the user clicks + Add Scenario */
  readonly addScenario = output<void>();
  /** Emitted when the user deletes a scenario by index */
  readonly removeScenario = output<number>();

  readonly activeScenarioIndex = signal<number>(0);

  onAddScenario(): void {
    const nextIndex = this.dealStructureArray().length;
    this.addScenario.emit();
    this.activeScenarioIndex.set(nextIndex);
  }

  selectScenarioTab(index: number): void {
    this.activeScenarioIndex.set(index);
  }

  setSelectedScenario(index: number): void {
    this.dealStructureArray().controls.forEach((ctrl, i) => {
      ctrl.get('selected')?.setValue(i === index, { emitEvent: false });
    });
  }

  onRemoveScenario(index: number): void {
    const arr = this.dealStructureArray();
    if (arr.length <= 1) return;

    const wasSelected = Boolean(arr.at(index).get('selected')?.value);
    this.removeScenario.emit(index);

    if (wasSelected) {
      this.setSelectedScenario(0);
    }

    const active = this.activeScenarioIndex();
    if (active >= arr.length) {
      this.activeScenarioIndex.set(Math.max(0, arr.length - 1));
    }
  }
}
