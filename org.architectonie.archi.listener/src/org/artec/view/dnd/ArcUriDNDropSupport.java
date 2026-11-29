package org.artec.view.dnd;

import java.util.Arrays;

import org.eclipse.gef.GraphicalViewer;
import org.eclipse.jface.util.TransferDropTargetListener;
import org.eclipse.swt.SWTError;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DropTarget;
import org.eclipse.swt.dnd.DropTargetAdapter;
import org.eclipse.swt.dnd.DropTargetEvent;
import org.eclipse.swt.dnd.FileTransfer;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.events.DragDetectEvent;
import org.eclipse.swt.events.DragDetectListener;
import org.eclipse.swt.events.MouseAdapter;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.events.MouseTrackListener;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;


public class ArcUriDNDropSupport {

    public static void enableURIDrop(GraphicalViewer viewer) {
        Control control = viewer.getControl();
        if (control == null || control.isDisposed()) {
            Display.getDefault().timerExec(500, () -> enableURIDrop(viewer));
            return;
        }

        // S'assurer d'être dans le thread UI
        if (control.getDisplay().getThread() != Thread.currentThread()) {
            control.getDisplay().asyncExec(() -> enableURIDrop(viewer));
            return;
        }

        // Forcer l'initialisation du Control
        Shell shell = control.getShell();

        // Trouver le parent du Control
        Composite parent = control.getParent();
        if (parent == null || parent.isDisposed()) {
            System.err.println("Parent non disponible.");
            return;
        }
        
        int i=7;
        while (parent!=null && i>0) {
	        // Ajouter le DropTarget
	        try {
	            //DropTarget dropTarget = new DropTarget(parent, DND.DROP_COPY);
	            //dropTarget.setTransfer(new Transfer[] { ArcUriTransfer.getInstance() });
	            
	            TransferDropTargetListener dropTargetListener = new TransferDropTargetListener() {
					
					@Override
					public void dropAccept(DropTargetEvent event) {
						// TODO Auto-generated method stub
						System.out.println("URI dropAccept : " + event);
					}
					
					@Override
					public void drop(DropTargetEvent event) {
						System.out.println("URI drop : " + event);
	                    if (ArcUriTransfer.getInstance().isSupportedType(event.currentDataType)) {
	                        String uri = new String((byte[]) event.data);
	                        System.out.println("URI déposée : " + uri);
	                        // Traiter l'URI ici
	                    }
						
					}
					
					@Override
					public void dragOver(DropTargetEvent event) {
						System.out.println("URI dragOver : " + event);
						// TODO Auto-generated method stub
						
					}
					
					@Override
					public void dragOperationChanged(DropTargetEvent event) {
						// TODO Auto-generated method stub
						System.out.println("URI dragOperationChanged : " + event);
					}
					
					@Override
					public void dragLeave(DropTargetEvent event) {
						System.out.println("URI dragLeave : " + event);
						// TODO Auto-generated method stub
						
					}
					
					@Override
					public void dragEnter(DropTargetEvent event) {
						System.out.println("URI dragEnter : " + event);
						// TODO Auto-generated method stub
						
					}
					
					@Override
					public boolean isEnabled(DropTargetEvent event) {
						// TODO Auto-generated method stub
						System.out.println("URI isEnabled : " + event);
						return true;
					}
					
					@Override
					public Transfer getTransfer() {
						System.out.println("URI getTransfer");
						return null;
					}
				};
	            // Create a drop target listener for this palette viewer
	            // this will enable model element creation by dragging a CombinatedTemplateCreationEntries 
	            // from the palette into the editor
	            viewer.addDropTargetListener(dropTargetListener);
	            
//	            dropTarget.addDropListener(new DropTargetAdapter() {
//	                @Override
//	                public void drop(DropTargetEvent event) {
//	                    if (ArcUriTransfer.getInstance().isSupportedType(event.currentDataType)) {
//	                        String uri = new String((byte[]) event.data);
//	                        System.out.println("URI déposée : " + uri);
//	                        // Traiter l'URI ici
//	                    }
//	                }
//	            });
	            i=0;
	            System.out.println("DND> enableURIDrop: OK lors de l'initialisation du DropTarget (" + i + ") sur :" + parent.getClass());
	        } catch (SWTError e) {
	            System.err.println("Erreur lors de l'initialisation du DropTarget : (" + i + ")"+ e.getMessage());
	            try {
	            	i--;
	            	parent = control.getParent();
	            	
	            }
	            catch (Exception ex) {
	            	parent = null;
	            }
	             
	        }
        }
        if (parent==null) {
        	System.err.println("Erreur lors de l'initialisation du DropTarget ");
        	Display.getDefault().timerExec(500, () -> enableURIDrop(viewer));  
        }
    }

 
	public static void enableGlobalURIDrop(Shell shell) {
        // Créer un DropTarget sur le Shell principal
        DropTarget dropTarget = new DropTarget(shell, DND.DROP_COPY | DND.DROP_MOVE);
        dropTarget.setTransfer(new Transfer[] { TextTransfer.getInstance(), FileTransfer.getInstance(), ArcUriTransfer.getInstance() });
             
        dropTarget.addDropListener(new DropTargetAdapter() {
            @Override
            public void dragOver(DropTargetEvent event) {
                // Accepter l'opération de drop
                event.detail = DND.DROP_COPY;
                System.out.println("DragOver détecté !");
            }

            @Override
            public void drop(DropTargetEvent event) {
                if (TextTransfer.getInstance().isSupportedType(event.currentDataType)) {
                    String text = (String) event.data;
                    System.out.println("Texte déposé : " + text);
                } else if (FileTransfer.getInstance().isSupportedType(event.currentDataType)) {
                    String[] files = (String[]) event.data;
                    System.out.println("Fichiers déposés : " + Arrays.toString(files));
                } else if (ArcUriTransfer.getInstance().isSupportedType(event.currentDataType)) {
                    String uri = new String((byte[]) event.data);
                    System.out.println("URI déposée : " + uri);
                }
            }
        });
    }
    
    public static void enableManualDnD(GraphicalViewer viewer) {
    	Control control = viewer.getControl();
        if (control == null || control.isDisposed()) {
            System.err.println("Control non disponible.");
            return;
        }

        // Vérifier que nous sommes dans le bon thread
        if (control.getDisplay().getThread() != Thread.currentThread()) {
            control.getDisplay().asyncExec(() -> enableManualDnD(viewer));
            return;
        }

        // Ajouter un listener pour le relâchement de la souris
		control.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseUp(MouseEvent e) {
                System.out.println("MouseUp détecté (simulant un drop) !");
                String[] data = ArcClipboardUtils.checkClipboardForData(control);
            }
        });
        
        // Ajouter un listener pour le relâchement de la souris
        control.addDragDetectListener(new DragDetectListener() {
			
			@Override
			public void dragDetected(DragDetectEvent e) {
                System.out.println("MouseDrag détecté (simulant un drag) !");
				
			}
        });

        control.addMouseTrackListener(new MouseTrackListener() {
			
			@Override
			public void mouseHover(MouseEvent e) {
				// TODO Auto-generated method stub
				
			}
			
			@Override
			public void mouseExit(MouseEvent e) {
				// TODO Auto-generated method stub
				
			}
			
			@Override
			public void mouseEnter(MouseEvent e) {
				System.out.println("MouseEnter détecté (simulant un enter) !" + e.getSource());
				
			}
		});
        
        
        // Ajouter un listener pour le mouvement de la souris (optionnel)
        control.addMouseMoveListener(event -> {
            System.out.println("MouseMove détecté (simulant un drag over) !");
        });
    }


    
    
    public static void enableExternalDrop(GraphicalViewer viewer) {
        Control control = viewer.getControl();
        if (control == null || control.isDisposed()) {
            Display.getDefault().timerExec(500, () -> enableURIDrop(viewer));
            return;
        }

        // S'assurer d'être dans le thread UI
        if (control.getDisplay().getThread() != Thread.currentThread()) {
            control.getDisplay().asyncExec(() -> enableURIDrop(viewer));
            return;
        }

        // Forcer l'initialisation du Control
        Shell shell = control.getShell();


        
        
        
        // Trouver le parent du Control
        Composite parent = control.getParent();
        if (parent == null || parent.isDisposed()) {
            System.err.println("Parent non disponible.");
            return;
        }
        
        // Créer un DropTarget sur le Control
        DropTarget dropTarget = new DropTarget(control, DND.DROP_DEFAULT | DND.DROP_COPY);

        // Définir les Transfer supportés
        Transfer[] transfers = new Transfer[] {
            FileTransfer.getInstance(),  // Pour les fichiers
            TextTransfer.getInstance(),  // Pour le texte/URI
            ArcUriTransfer.getInstance() // Si disponible (nécessite une implémentation personnalisée)
        };
        dropTarget.setTransfer(transfers);

        // Ajouter un DropTargetListener
        dropTarget.addDropListener(new DropTargetAdapter() {
            @Override
            public void dragEnter(DropTargetEvent event) {
                // Accepter l'opération de drop
                event.detail = DND.DROP_COPY;
                System.out.println("DragEnter : Opération acceptée.");
            }

            @Override
            public void dragOver(DropTargetEvent event) {
                // Feedback visuel pendant le glisser
                event.feedback = DND.FEEDBACK_SELECT | DND.FEEDBACK_SCROLL;
                System.out.println("DragOver : Survol détecté.");
            }

            @Override
            public void drop(DropTargetEvent event) {
                System.out.println("Drop : Données déposées !");

                // Récupérer les données selon le type de Transfer
                if (FileTransfer.getInstance().isSupportedType(event.currentDataType)) {
                    String[] files = (String[]) event.data;
                    System.out.println("Fichiers déposés : " + Arrays.toString(files));
                    // Traiter les fichiers ici
                }
                else if (TextTransfer.getInstance().isSupportedType(event.currentDataType)) {
                    String text = (String) event.data;
                    System.out.println("Texte/URI déposé : " + text);
                    // Traiter le texte/URI ici
                }
            }
        });
    }
}
    

